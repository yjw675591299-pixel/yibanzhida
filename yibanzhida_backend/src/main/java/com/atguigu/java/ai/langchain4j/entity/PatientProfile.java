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
@TableName("patient_profile")
public class PatientProfile {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("full_name")
    private String fullName;

    private String phone;

    private String gender;

    private Integer age;

    @TableField("id_card")
    private String idCard;

    @TableField("emergency_contact")
    private String emergencyContact;

    @TableField("blood_type")
    private String bloodType;

    private String allergies;

    @TableField("chronic_conditions")
    private String chronicConditions;

    @TableField("medical_history")
    private String medicalHistory;

    @TableField("current_symptoms")
    private String currentSymptoms;

    @TableField("updated_at")
    private String updatedAt;
}
