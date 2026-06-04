package com.atguigu.java.ai.langchain4j.dto;

import lombok.Data;

@Data
public class PatientAppointmentRequest {
    private String department;
    private String date;
    private String time;
    private String doctorName;
    private String symptomNote;
}
