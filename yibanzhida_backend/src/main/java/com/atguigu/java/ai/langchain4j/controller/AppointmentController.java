package com.atguigu.java.ai.langchain4j.controller;

import com.atguigu.java.ai.langchain4j.dto.AppointmentAvailability;
import com.atguigu.java.ai.langchain4j.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "号源查询")
@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @Operation(summary = "查询号源")
    @GetMapping("/availability")
    public AppointmentAvailability queryAvailability(
            @RequestParam("department") String department,
            @RequestParam("date") String date,
            @RequestParam("time") String time
    ) {
        return appointmentService.queryAvailability(department, date, time);
    }
}
