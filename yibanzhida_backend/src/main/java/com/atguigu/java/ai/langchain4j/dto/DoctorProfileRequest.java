package com.atguigu.java.ai.langchain4j.dto;

import lombok.Data;

@Data
public class DoctorProfileRequest {
    private String fullName;
    private String scheduleDoctorName;
    private String department;
    private String title;
    private String introduction;
}
