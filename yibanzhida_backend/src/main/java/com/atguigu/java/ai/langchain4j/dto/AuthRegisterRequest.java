package com.atguigu.java.ai.langchain4j.dto;

import lombok.Data;

@Data
public class AuthRegisterRequest {
    private String username;
    private String password;
    private String role;
    private String displayName;
    private String fullName;
    private String scheduleDoctorName;
    private String department;
    private String title;
    private String phone;
}
