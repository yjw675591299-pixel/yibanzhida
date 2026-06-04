package com.atguigu.java.ai.langchain4j.dto;

import java.util.List;

public record AppointmentAvailability(
        String department,
        String date,
        String time,
        int totalSlots,
        int remainingSlots,
        List<DoctorSlot> doctors
) {
    public record DoctorSlot(String doctorName, int remainingSlots) {
    }
}
