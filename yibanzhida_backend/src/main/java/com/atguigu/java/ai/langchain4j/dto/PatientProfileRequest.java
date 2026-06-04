package com.atguigu.java.ai.langchain4j.dto;

import lombok.Data;

@Data
public class PatientProfileRequest {
    private String fullName;
    private String phone;
    private String gender;
    private Integer age;
    private String idCard;
    private String emergencyContact;
    private String bloodType;
    private String allergies;
    private String chronicConditions;
    private String medicalHistory;
    private String currentSymptoms;
}
