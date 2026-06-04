package com.atguigu.java.ai.langchain4j.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final String medicalRecordDir;

    public WebConfig(
            AuthInterceptor authInterceptor,
            @Value("${app.storage.local-dir:./uploaded-medical-records}") String medicalRecordDir
    ) {
        this.authInterceptor = authInterceptor;
        this.medicalRecordDir = medicalRecordDir;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor).addPathPatterns("/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Path.of(medicalRecordDir).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/files/records/**").addResourceLocations(location.endsWith("/") ? location : location + "/");
    }
}
