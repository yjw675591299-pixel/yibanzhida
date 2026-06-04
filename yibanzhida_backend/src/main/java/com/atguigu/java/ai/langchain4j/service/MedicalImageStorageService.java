package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.dto.MedicalRecordUploadResponse;
import com.atguigu.java.ai.langchain4j.exception.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.UUID;

@Service
public class MedicalImageStorageService {

    private static final long MAX_FILE_SIZE = 10L * 1024L * 1024L;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String localDir;
    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;

    public MedicalImageStorageService(
            @Value("${app.storage.local-dir:./uploaded-medical-records}") String localDir,
            @Value("${app.storage.cloudinary.cloud-name:}") String cloudName,
            @Value("${app.storage.cloudinary.api-key:}") String apiKey,
            @Value("${app.storage.cloudinary.api-secret:}") String apiSecret
    ) {
        this.localDir = localDir;
        this.cloudName = cloudName;
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
    }

    public MedicalRecordUploadResponse uploadPatientRecord(MultipartFile file, Long patientUserId, String description) {
        validateFile(file);
        try {
            if (isCloudinaryEnabled()) {
                return uploadToCloudinary(file, patientUserId, description);
            }
            return uploadToLocal(file, patientUserId);
        } catch (IOException exception) {
            throw new BusinessException("电子病历上传失败: " + exception.getMessage());
        }
    }

    private MedicalRecordUploadResponse uploadToLocal(MultipartFile file, Long patientUserId) throws IOException {
        Path dir = Path.of(localDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);
        String originalName = Objects.requireNonNullElse(file.getOriginalFilename(), "record.bin");
        String extension = originalName.contains(".") ? originalName.substring(originalName.lastIndexOf('.')) : defaultExtension(file);
        String storedName = "patient-" + patientUserId + "-" + UUID.randomUUID().toString().replace("-", "") + extension;
        Files.write(dir.resolve(storedName), file.getBytes());
        return new MedicalRecordUploadResponse(originalName, "/api/files/records/" + storedName, "local", storedName);
    }

    private MedicalRecordUploadResponse uploadToCloudinary(MultipartFile file, Long patientUserId, String description) throws IOException {
        MultipartBodyBuilder bodyBuilder = new MultipartBodyBuilder();
        ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return file.getOriginalFilename();
            }
        };

        bodyBuilder.part("file", resource)
                .filename(file.getOriginalFilename())
                .contentType(resolveMediaType(file));
        bodyBuilder.part("folder", "medicine-ai/patient-" + patientUserId);
        if (StringUtils.hasText(description)) {
            bodyBuilder.part("context", "caption=" + description.trim());
        }

        String response = WebClient.builder()
                .baseUrl("https://api.cloudinary.com/v1_1/" + cloudName)
                .defaultHeaders(headers -> headers.setBasicAuth(apiKey, apiSecret))
                .build()
                .post()
                .uri("/auto/upload")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .bodyValue(bodyBuilder.build())
                .retrieve()
                .bodyToMono(String.class)
                .block();

        JsonNode root = objectMapper.readTree(response);
        return new MedicalRecordUploadResponse(
                root.path("original_filename").asText(file.getOriginalFilename()),
                root.path("secure_url").asText(),
                "cloudinary",
                root.path("public_id").asText()
        );
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请先选择要上传的电子病历文件");
        }
        if (!isSupportedFile(file)) {
            throw new BusinessException("目前仅支持 JPG、PNG、WEBP 等图片以及 PDF 电子病历");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException("单个电子病历文件请控制在 10MB 以内");
        }
    }

    private boolean isCloudinaryEnabled() {
        return StringUtils.hasText(cloudName) && StringUtils.hasText(apiKey) && StringUtils.hasText(apiSecret);
    }

    private boolean isSupportedFile(MultipartFile file) {
        String contentType = file.getContentType();
        String originalName = Objects.requireNonNullElse(file.getOriginalFilename(), "").toLowerCase();
        return (StringUtils.hasText(contentType) && contentType.startsWith("image/"))
                || MediaType.APPLICATION_PDF_VALUE.equalsIgnoreCase(contentType)
                || originalName.endsWith(".pdf");
    }

    private String defaultExtension(MultipartFile file) {
        if (MediaType.APPLICATION_PDF_VALUE.equalsIgnoreCase(file.getContentType())) {
            return ".pdf";
        }
        return ".png";
    }

    private MediaType resolveMediaType(MultipartFile file) {
        if (!StringUtils.hasText(file.getContentType())) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        return MediaType.parseMediaType(file.getContentType());
    }
}
