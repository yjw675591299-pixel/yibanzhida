package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.dto.MedicalRecordAnalysisResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.reactive.function.client.WebClient;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class MedicalRecordAnalysisService {

    private static final int MAX_STORED_TEXT_LENGTH = 20000;
    private static final int MAX_SUMMARY_INPUT_LENGTH = 8000;

    private final String baseUrl;
    private final String apiKey;
    private final String summaryModelName;
    private final String visionModelName;
    private final int minPdfTextLength;
    private final int maxPdfOcrPages;
    private final int pdfRenderDpi;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public MedicalRecordAnalysisService(
            @Value("${langchain4j.open-ai.chat-model.base-url:}") String baseUrl,
            @Value("${langchain4j.open-ai.chat-model.api-key:}") String apiKey,
            @Value("${langchain4j.open-ai.chat-model.model-name:}") String summaryModelName,
            @Value("${app.medical-record.vision-model:qwen-vl-ocr-latest}") String visionModelName,
            @Value("${app.medical-record.min-pdf-text-length:80}") int minPdfTextLength,
            @Value("${app.medical-record.max-pdf-ocr-pages:3}") int maxPdfOcrPages,
            @Value("${app.medical-record.pdf-render-dpi:144}") int pdfRenderDpi
    ) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.summaryModelName = summaryModelName;
        this.visionModelName = visionModelName;
        this.minPdfTextLength = minPdfTextLength;
        this.maxPdfOcrPages = maxPdfOcrPages;
        this.pdfRenderDpi = pdfRenderDpi;
    }

    public MedicalRecordAnalysisResult analyzeRecord(MultipartFile file, String description) {
        String fileType = detectFileType(file);
        try {
            byte[] bytes = file.getBytes();
            if ("PDF".equals(fileType)) {
                return analyzePdf(file, bytes, description);
            }
            return analyzeImage(file, bytes, description);
        } catch (Exception exception) {
            return new MedicalRecordAnalysisResult(
                    fileType,
                    "ANALYSIS_FAILED",
                    null,
                    buildFailedSummary(description)
            );
        }
    }

    private MedicalRecordAnalysisResult analyzePdf(MultipartFile file, byte[] bytes, String description) throws IOException {
        String pdfText = normalizeText(extractPdfText(bytes));
        String ocrText = "";
        String status;

        if (hasEnoughText(pdfText)) {
            status = "TEXT_EXTRACTED";
        } else {
            ocrText = normalizeText(ocrPdfPages(bytes));
            if (hasUsefulText(ocrText) && hasUsefulText(pdfText)) {
                status = "MIXED_EXTRACTION";
            } else if (hasUsefulText(ocrText)) {
                status = "OCR_COMPLETED";
            } else if (hasUsefulText(pdfText)) {
                status = "PARTIAL_TEXT";
            } else {
                status = "NO_TEXT_DETECTED";
            }
        }

        String extractedText = mergeText(pdfText, ocrText);
        String aiSummary = buildSummary(file.getOriginalFilename(), "PDF", description, extractedText, status);
        return new MedicalRecordAnalysisResult(
                "PDF",
                status,
                truncate(extractedText, MAX_STORED_TEXT_LENGTH),
                aiSummary
        );
    }

    private MedicalRecordAnalysisResult analyzeImage(MultipartFile file, byte[] bytes, String description) {
        String extractedText = normalizeText(ocrImage(bytes, resolveImageContentType(file.getContentType())));
        String status = hasUsefulText(extractedText) ? "OCR_COMPLETED" : "NO_TEXT_DETECTED";
        String aiSummary = buildSummary(file.getOriginalFilename(), "IMAGE", description, extractedText, status);
        return new MedicalRecordAnalysisResult(
                "IMAGE",
                status,
                truncate(extractedText, MAX_STORED_TEXT_LENGTH),
                aiSummary
        );
    }

    private String extractPdfText(byte[] bytes) throws IOException {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(bytes))) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String ocrPdfPages(byte[] bytes) throws IOException {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(bytes))) {
            PDFRenderer renderer = new PDFRenderer(document);
            int pageCount = Math.min(document.getNumberOfPages(), maxPdfOcrPages);
            List<String> pageTexts = new ArrayList<>();
            for (int pageIndex = 0; pageIndex < pageCount; pageIndex++) {
                BufferedImage image = renderer.renderImageWithDPI(pageIndex, pdfRenderDpi);
                String pageText = normalizeText(ocrImage(toPngBytes(image), MediaType.IMAGE_PNG_VALUE));
                if (hasUsefulText(pageText)) {
                    pageTexts.add("第 " + (pageIndex + 1) + " 页\n" + pageText);
                }
            }
            return String.join("\n\n", pageTexts);
        }
    }

    private byte[] toPngBytes(BufferedImage image) throws IOException {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", outputStream);
            return outputStream.toByteArray();
        }
    }

    private String ocrImage(byte[] bytes, String contentType) {
        if (!isAiAvailable()) {
            return "";
        }

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("model", visionModelName);
        request.put("messages", List.of(Map.of(
                "role", "user",
                "content", List.of(
                        Map.of("type", "text", "text", buildOcrPrompt()),
                        Map.of("type", "image_url", "image_url", Map.of("url", toDataUrl(bytes, contentType)))
                )
        )));
        request.put("temperature", 0);
        request.put("max_tokens", 2000);

        try {
            return cleanModelText(postChatCompletion(request));
        } catch (Exception exception) {
            return "";
        }
    }

    private String buildSummary(String fileName, String fileType, String description, String extractedText, String status) {
        if (!hasUsefulText(extractedText)) {
            return "已完成文件上传，但暂未从该" + ("PDF".equals(fileType) ? "PDF" : "图片")
                    + "中提取到清晰文本。医生仍可直接打开原始文件查看。";
        }
        if (!isAiAvailable()) {
            return buildFallbackSummary(fileName, description, extractedText, status);
        }

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of(
                "role", "system",
                "content", "你是临床病历整理助手。请根据电子病历提取结果输出简洁中文摘要，包含主诉/就诊原因、检查或诊断要点、既往史或风险点、建议医生优先关注内容。不要使用Markdown，不要编造。"
        ));
        messages.add(Map.of(
                "role", "user",
                "content", buildSummaryPrompt(fileName, fileType, description, extractedText, status)
        ));

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("model", summaryModelName);
        request.put("temperature", 0.2);
        request.put("messages", messages);

        try {
            String summary = cleanModelText(postChatCompletion(request));
            if (StringUtils.hasText(summary)) {
                return summary;
            }
        } catch (Exception ignored) {
        }
        return buildFallbackSummary(fileName, description, extractedText, status);
    }

    private String buildSummaryPrompt(String fileName, String fileType, String description, String extractedText, String status) {
        StringBuilder builder = new StringBuilder();
        builder.append("文件名称：").append(defaultText(fileName)).append('\n');
        builder.append("文件类型：").append(fileType).append('\n');
        builder.append("上传说明：").append(defaultText(description)).append('\n');
        builder.append("提取状态：").append(status).append('\n');
        builder.append("提取文本：\n").append(truncate(extractedText, MAX_SUMMARY_INPUT_LENGTH));
        return builder.toString();
    }

    private String buildFallbackSummary(String fileName, String description, String extractedText, String status) {
        String preview = truncate(extractedText.replace('\n', ' '), 180);
        return "文件：" + defaultText(fileName)
                + "；说明：" + defaultText(description)
                + "；提取状态：" + status
                + "；文本摘要：" + (StringUtils.hasText(preview) ? preview : "已提取，但未形成更完整摘要。");
    }

    private String buildFailedSummary(String description) {
        return "文件已上传，但本次自动解析失败。"
                + (StringUtils.hasText(description) ? " 上传说明：" + description.trim() : "")
                + " 医生仍可直接查看原始文件。";
    }

    private String buildOcrPrompt() {
        return "请提取图片中的全部医疗文字，保持原有顺序，尽量保留项目名、数值和结论。只返回纯文本，不要解释，不要Markdown。如果看不清，请只返回“无法清晰识别”。";
    }

    private String postChatCompletion(Map<String, Object> request) throws IOException {
        String response = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .build()
                .post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(String.class)
                .block();

        JsonNode root = objectMapper.readTree(response);
        JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
        if (contentNode.isTextual()) {
            return contentNode.asText();
        }
        if (contentNode.isArray()) {
            StringBuilder builder = new StringBuilder();
            for (JsonNode node : contentNode) {
                if (node.has("text")) {
                    builder.append(node.path("text").asText()).append('\n');
                } else if (node.isTextual()) {
                    builder.append(node.asText()).append('\n');
                }
            }
            return builder.toString().trim();
        }
        return "";
    }

    private String mergeText(String first, String second) {
        if (hasUsefulText(first) && hasUsefulText(second)) {
            return first + "\n\n" + second;
        }
        if (hasUsefulText(first)) {
            return first;
        }
        if (hasUsefulText(second)) {
            return second;
        }
        return "";
    }

    private boolean hasEnoughText(String text) {
        return hasUsefulText(text) && text.replaceAll("\\s+", "").length() >= minPdfTextLength;
    }

    private boolean hasUsefulText(String text) {
        if (!StringUtils.hasText(text)) {
            return false;
        }
        String normalized = text.replaceAll("\\s+", "");
        return normalized.length() >= 4
                && !normalized.equals("无法清晰识别")
                && !normalized.equalsIgnoreCase("null");
    }

    private String cleanModelText(String text) {
        String normalized = normalizeText(text);
        if (normalized.startsWith("```")) {
            normalized = normalized.replace("```text", "").replace("```", "").trim();
        }
        return normalized;
    }

    private String normalizeText(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }
        return text.replace("\r\n", "\n")
                .replace('\r', '\n')
                .replaceAll("[\\t\\x0B\\f]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }

    private String truncate(String text, int limit) {
        if (!StringUtils.hasText(text) || text.length() <= limit) {
            return text;
        }
        return text.substring(0, limit) + "...";
    }

    private String detectFileType(MultipartFile file) {
        String contentType = file.getContentType();
        String originalName = Objects.requireNonNullElse(file.getOriginalFilename(), "").toLowerCase();
        if (MediaType.APPLICATION_PDF_VALUE.equalsIgnoreCase(contentType) || originalName.endsWith(".pdf")) {
            return "PDF";
        }
        return "IMAGE";
    }

    private String resolveImageContentType(String contentType) {
        return StringUtils.hasText(contentType) ? contentType : MediaType.IMAGE_PNG_VALUE;
    }

    private String toDataUrl(byte[] bytes, String contentType) {
        return "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(bytes);
    }

    private boolean isAiAvailable() {
        return StringUtils.hasText(baseUrl) && StringUtils.hasText(apiKey) && StringUtils.hasText(summaryModelName);
    }

    private String defaultText(String value) {
        return StringUtils.hasText(value) ? value.trim() : "未填写";
    }
}
