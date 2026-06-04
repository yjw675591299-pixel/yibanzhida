package com.atguigu.java.ai.langchain4j.dto;

import lombok.Data;

@Data
public class AuthLoginRequest {
    private String username;
    private String password;
    private String role;
}
