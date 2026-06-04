package com.atguigu.java.ai.langchain4j.dto;

public record MedicalRecordUploadResponse(
        String fileName,
        String fileUrl,
        String storageProvider,
        String publicId
) {
}
