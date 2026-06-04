package com.atguigu.java.ai.langchain4j.dto;

public record MedicalRecordAnalysisResult(
        String fileType,
        String analysisStatus,
        String extractedText,
        String aiSummary
) {
}
