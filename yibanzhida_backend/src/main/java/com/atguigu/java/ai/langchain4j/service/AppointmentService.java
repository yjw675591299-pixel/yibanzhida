package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.dto.AppointmentAvailability;
import com.atguigu.java.ai.langchain4j.entity.Appointment;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface AppointmentService extends IService<Appointment> {
    Appointment getOne(Appointment appointment);

    AppointmentAvailability queryAvailability(String department, String date, String time);

    String assignDoctor(String department, String date, String time, String doctorName);

    boolean hasAvailability(String department, String date, String time, String doctorName);

    List<Appointment> listByPatientUserId(Long patientUserId);

    List<Appointment> listByDoctorUserId(Long doctorUserId);

    List<Appointment> listByDoctorUserIdAndPatientUserId(Long doctorUserId, Long patientUserId);

    Long resolveDoctorUserId(String doctorName);

    void bindDoctorAppointments(Long doctorUserId, String boundDoctorName);
}
