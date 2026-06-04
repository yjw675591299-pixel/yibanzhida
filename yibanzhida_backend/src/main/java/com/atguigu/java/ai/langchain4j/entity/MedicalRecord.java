package com.atguigu.java.ai.langchain4j.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("medical_record")
public class MedicalRecord {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("patient_user_id")
    private Long patientUserId;

    @TableField("file_name")
    private String fileName;

    @TableField("file_url")
    private String fileUrl;

    @TableField("storage_provider")
    private String storageProvider;

    @TableField("public_id")
    private String publicId;

    @TableField("file_type")
    private String fileType;

    @TableField("analysis_status")
    private String analysisStatus;

    @TableField("extracted_text")
    private String extractedText;

    @TableField("ai_summary")
    private String aiSummary;

    private String description;

    @TableField("uploaded_at")
    private String uploadedAt;
}
