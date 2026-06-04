package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.entity.ConsultationMessage;
import com.atguigu.java.ai.langchain4j.entity.PatientProfile;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ConsultationSummaryService {

    private final String baseUrl;
    private final String apiKey;
    private final String modelName;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ConsultationSummaryService(
            @Value("${langchain4j.open-ai.chat-model.base-url:}") String baseUrl,
            @Value("${langchain4j.open-ai.chat-model.api-key:}") String apiKey,
            @Value("${langchain4j.open-ai.chat-model.model-name:}") String modelName
    ) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.modelName = modelName;
    }

    public String summarizePatientConsultation(PatientProfile profile, List<ConsultationMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return "暂无 AI 咨询记录，医生可先查看患者资料和既往病历。";
        }
        if (!StringUtils.hasText(baseUrl) || !StringUtils.hasText(apiKey) || !StringUtils.hasText(modelName)) {
            return buildFallbackSummary(profile, messages);
        }

        try {
            List<Map<String, String>> payloadMessages = new ArrayList<>();
            payloadMessages.add(Map.of(
                    "role", "system",
                    "content", "你是一名临床门诊医生助手。请把患者与 AI 的咨询内容总结成医生工作摘要，使用简洁中文，包含：主要症状、病史与基础信息、患者已做事项、医生建议重点追问。不要使用 Markdown。"
            ));
            payloadMessages.add(Map.of("role", "user", "content", buildPrompt(profile, messages)));

            Map<String, Object> request = Map.of(
                    "model", modelName,
                    "temperature", 0.2,
                    "messages", payloadMessages
            );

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
            String content = root.path("choices").path(0).path("message").path("content").asText();
            return StringUtils.hasText(content) ? content.trim() : buildFallbackSummary(profile, messages);
        } catch (Exception exception) {
            return buildFallbackSummary(profile, messages);
        }
    }

    private String buildPrompt(PatientProfile profile, List<ConsultationMessage> messages) {
        StringBuilder builder = new StringBuilder();
        builder.append("患者资料：\n");
        if (profile != null) {
            builder.append("姓名：").append(defaultText(profile.getFullName())).append('\n');
            builder.append("年龄：").append(profile.getAge() == null ? "未填写" : profile.getAge()).append('\n');
            builder.append("性别：").append(defaultText(profile.getGender())).append('\n');
            builder.append("当前症状：").append(defaultText(profile.getCurrentSymptoms())).append('\n');
            builder.append("慢性病：").append(defaultText(profile.getChronicConditions())).append('\n');
            builder.append("过敏史：").append(defaultText(profile.getAllergies())).append('\n');
            builder.append("既往病史：").append(defaultText(profile.getMedicalHistory())).append('\n');
        } else {
            builder.append("暂无患者资料\n");
        }
        builder.append("\n最近 AI 咨询记录：\n");
        for (int i = messages.size() - 1; i >= 0; i--) {
            ConsultationMessage message = messages.get(i);
            builder.append("[").append("user".equalsIgnoreCase(message.getMessageRole()) ? "患者" : "AI").append("] ")
                    .append(message.getContent())
                    .append('\n');
        }
        return builder.toString();
    }

    private String buildFallbackSummary(PatientProfile profile, List<ConsultationMessage> messages) {
        StringBuilder builder = new StringBuilder();
        builder.append("主要症状：");
        builder.append(profile != null && StringUtils.hasText(profile.getCurrentSymptoms()) ? profile.getCurrentSymptoms().trim() : "患者暂未在资料中明确填写主要症状。");
        builder.append("\n病史与基础信息：");
        if (profile != null) {
            builder.append("既往病史=").append(defaultText(profile.getMedicalHistory()))
                    .append("；慢性病=").append(defaultText(profile.getChronicConditions()))
                    .append("；过敏史=").append(defaultText(profile.getAllergies()));
        } else {
            builder.append("暂无患者资料。");
        }
        builder.append("\n近期咨询要点：");
        int limit = Math.min(4, messages.size());
        for (int i = 0; i < limit; i++) {
            ConsultationMessage message = messages.get(i);
            builder.append(i + 1).append(". ")
                    .append("user".equalsIgnoreCase(message.getMessageRole()) ? "患者说：" : "AI 回复：")
                    .append(message.getContent().replace('\n', ' '))
                    .append(' ');
        }
        builder.append("\n建议医生重点追问：症状持续时间、加重因素、近期用药、检查结果以及既往类似发作情况。");
        return builder.toString();
    }

    private String defaultText(String value) {
        return StringUtils.hasText(value) ? value.trim() : "未填写";
    }
}
