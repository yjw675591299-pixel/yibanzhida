package com.atguigu.java.ai.langchain4j.service.impl;

import com.atguigu.java.ai.langchain4j.dto.AppointmentAvailability;
import com.atguigu.java.ai.langchain4j.entity.Appointment;
import com.atguigu.java.ai.langchain4j.entity.DoctorProfile;
import com.atguigu.java.ai.langchain4j.mapper.AppointmentMapper;
import com.atguigu.java.ai.langchain4j.service.AppointmentService;
import com.atguigu.java.ai.langchain4j.service.DoctorProfileService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AppointmentServiceImpl extends ServiceImpl<AppointmentMapper, Appointment> implements AppointmentService {

    private static final int SLOT_CAPACITY = 3;

    private static final String DEPT_INTERNAL = "\u5185\u79d1";
    private static final String DEPT_NEUROLOGY = "\u795e\u7ecf\u5185\u79d1";
    private static final String DEPT_PEDIATRICS = "\u513f\u79d1";
    private static final String DEPT_ORTHOPEDICS = "\u9aa8\u79d1";
    private static final String DEPT_OPHTHALMOLOGY = "\u773c\u79d1";
    private static final String DEPT_ENT = "\u8033\u9f3b\u5589\u79d1";
    private static final String DEPT_DERMATOLOGY = "\u76ae\u80a4\u79d1";
    private static final String DEPT_GASTROENTEROLOGY = "\u6d88\u5316\u5185\u79d1";
    private static final String DEPT_CARDIOLOGY = "\u5fc3\u5185\u79d1";
    private static final String DEPT_FEVER = "\u53d1\u70ed\u95e8\u8bca";

    private static final String TIME_AM = "\u4e0a\u5348";
    private static final String TIME_AM_ALIAS = "\u65e9\u4e0a";
    private static final String TIME_PM = "\u4e0b\u5348";
    private static final String TIME_PM_ALIAS = "\u665a\u4e0a";

    private final DoctorProfileService doctorProfileService;
    private final Map<String, List<String>> doctorSchedule = buildDoctorSchedule();
    private final Map<String, String> departmentAliases = buildDepartmentAliases();

    public AppointmentServiceImpl(DoctorProfileService doctorProfileService) {
        this.doctorProfileService = doctorProfileService;
    }

    @Override
    public Appointment getOne(Appointment appointment) {
        LambdaQueryWrapper<Appointment> query = new LambdaQueryWrapper<>();
        
        if (appointment.getPatientUserId() != null) {
            query.eq(Appointment::getPatientUserId, appointment.getPatientUserId());
        } else {
            query.eq(Appointment::getUsername, normalizeText(appointment.getUsername()))
                 .eq(Appointment::getIdCard, normalizeText(appointment.getIdCard()));
        }
        
        return baseMapper.selectOne(query
                .eq(Appointment::getDepartment, normalizeDepartment(appointment.getDepartment()))
                .eq(Appointment::getDate, normalizeText(appointment.getDate()))
                .eq(Appointment::getTime, normalizeTime(appointment.getTime())));
    }

    @Override
    public AppointmentAvailability queryAvailability(String department, String date, String time) {
        String normalizedDepartment = normalizeDepartment(department);
        String normalizedDate = normalizeText(date);
        String normalizedTime = normalizeTime(time);
        List<String> doctors = doctorSchedule.getOrDefault(normalizedDepartment, List.of());
        if (!StringUtils.hasText(normalizedDate) || !isValidTime(normalizedTime) || doctors.isEmpty()) {
            return new AppointmentAvailability(normalizedDepartment, normalizedDate, normalizedTime, 0, 0, List.of());
        }

        List<AppointmentAvailability.DoctorSlot> doctorSlots = doctors.stream()
                .map(doctor -> new AppointmentAvailability.DoctorSlot(
                        doctor,
                        remainingSlots(normalizedDepartment, normalizedDate, normalizedTime, doctor)
                ))
                .toList();

        int totalSlots = doctors.size() * SLOT_CAPACITY;
        int remainingSlots = doctorSlots.stream().mapToInt(AppointmentAvailability.DoctorSlot::remainingSlots).sum();
        return new AppointmentAvailability(normalizedDepartment, normalizedDate, normalizedTime, totalSlots, remainingSlots, doctorSlots);
    }

    @Override
    public String assignDoctor(String department, String date, String time, String doctorName) {
        String normalizedDepartment = normalizeDepartment(department);
        String normalizedDate = normalizeText(date);
        String normalizedTime = normalizeTime(time);
        List<String> doctors = doctorSchedule.getOrDefault(normalizedDepartment, List.of());
        if (doctors.isEmpty() || !StringUtils.hasText(normalizedDate) || !isValidTime(normalizedTime)) {
            return null;
        }

        String requestedDoctor = normalizeText(doctorName);
        if (StringUtils.hasText(requestedDoctor)) {
            if (!doctors.contains(requestedDoctor)) {
                return null;
            }
            return remainingSlots(normalizedDepartment, normalizedDate, normalizedTime, requestedDoctor) > 0 ? requestedDoctor : null;
        }

        return doctors.stream()
                .filter(doctor -> remainingSlots(normalizedDepartment, normalizedDate, normalizedTime, doctor) > 0)
                .findFirst()
                .orElse(null);
    }

    @Override
    public boolean hasAvailability(String department, String date, String time, String doctorName) {
        return assignDoctor(department, date, time, doctorName) != null;
    }

    @Override
    public List<Appointment> listByPatientUserId(Long patientUserId) {
        return list(new LambdaQueryWrapper<Appointment>()
                .eq(Appointment::getPatientUserId, patientUserId)
                .orderByDesc(Appointment::getDate)
                .orderByDesc(Appointment::getTime)
                .orderByDesc(Appointment::getCreatedAt));
    }

    @Override
    public List<Appointment> listByDoctorUserId(Long doctorUserId) {
        if (doctorUserId == null) {
            return List.of();
        }
        return list(new LambdaQueryWrapper<Appointment>()
                .eq(Appointment::getDoctorUserId, doctorUserId)
                .orderByAsc(Appointment::getDate)
                .orderByAsc(Appointment::getTime)
                .orderByDesc(Appointment::getCreatedAt));
    }

    @Override
    public List<Appointment> listByDoctorUserIdAndPatientUserId(Long doctorUserId, Long patientUserId) {
        if (doctorUserId == null || patientUserId == null) {
            return List.of();
        }
        return list(new LambdaQueryWrapper<Appointment>()
                .eq(Appointment::getDoctorUserId, doctorUserId)
                .eq(Appointment::getPatientUserId, patientUserId)
                .orderByDesc(Appointment::getDate)
                .orderByDesc(Appointment::getTime)
                .orderByDesc(Appointment::getCreatedAt));
    }

    @Override
    public Long resolveDoctorUserId(String doctorName) {
        DoctorProfile profile = doctorProfileService.findByBoundDoctorName(normalizeText(doctorName));
        return profile == null ? null : profile.getUserId();
    }

    @Override
    public void bindDoctorAppointments(Long doctorUserId, String boundDoctorName) {
        if (doctorUserId == null || !StringUtils.hasText(boundDoctorName)) {
            return;
        }
        List<Appointment> pendingBindings = list(new LambdaQueryWrapper<Appointment>()
                .isNull(Appointment::getDoctorUserId)
                .eq(Appointment::getDoctorName, boundDoctorName.trim()));
        if (pendingBindings.isEmpty()) {
            return;
        }
        pendingBindings.forEach(item -> item.setDoctorUserId(doctorUserId));
        updateBatchById(pendingBindings);
    }

    private int remainingSlots(String department, String date, String time, String doctorName) {
        long bookedCount = count(new LambdaQueryWrapper<Appointment>()
                .eq(Appointment::getDepartment, department)
                .eq(Appointment::getDate, date)
                .eq(Appointment::getTime, time)
                .eq(Appointment::getDoctorName, doctorName));
        return Math.max(0, SLOT_CAPACITY - (int) bookedCount);
    }

    private String normalizeDepartment(String department) {
        String normalized = normalizeText(department);
        if (!StringUtils.hasText(normalized)) {
            return normalized;
        }
        return departmentAliases.getOrDefault(normalized, normalized);
    }

    private String normalizeTime(String time) {
        String normalized = normalizeText(time);
        if (TIME_AM.equals(normalized) || TIME_AM_ALIAS.equals(normalized)) {
            return TIME_AM;
        }
        if (TIME_PM.equals(normalized) || TIME_PM_ALIAS.equals(normalized)) {
            return TIME_PM;
        }
        return normalized;
    }

    private boolean isValidTime(String time) {
        return TIME_AM.equals(time) || TIME_PM.equals(time);
    }

    private String normalizeText(String value) {
        return value == null ? null : value.trim();
    }

    private Map<String, List<String>> buildDoctorSchedule() {
        Map<String, List<String>> schedule = new LinkedHashMap<>();
        schedule.put(DEPT_INTERNAL, List.of("\u738b\u654f", "\u674e\u6609"));
        schedule.put(DEPT_NEUROLOGY, List.of("\u9648\u6d69", "\u5468\u5b81"));
        schedule.put(DEPT_PEDIATRICS, List.of("\u5218\u60a6", "\u8d75\u6674"));
        schedule.put(DEPT_ORTHOPEDICS, List.of("\u5b59\u51ef", "\u6797\u5ddd"));
        schedule.put(DEPT_OPHTHALMOLOGY, List.of("\u8bb8\u5c9a", "\u6c88\u8d8a"));
        schedule.put(DEPT_ENT, List.of("\u5434\u51e1", "\u4f55\u5b89"));
        schedule.put(DEPT_DERMATOLOGY, List.of("\u5510\u6b23", "\u7a0b\u58a8"));
        schedule.put(DEPT_GASTROENTEROLOGY, List.of("\u987e\u822a", "\u9ad8\u598d"));
        schedule.put(DEPT_CARDIOLOGY, List.of("\u9093\u777f", "\u97e9\u949f"));
        schedule.put(DEPT_FEVER, List.of("\u5f90\u6e05", "\u51af\u5c9a"));
        return schedule;
    }

    private Map<String, String> buildDepartmentAliases() {
        Map<String, String> aliases = new LinkedHashMap<>();
        aliases.put("\u666e\u901a\u5185\u79d1", DEPT_INTERNAL);
        aliases.put("\u5185\u4e00\u79d1", DEPT_INTERNAL);
        aliases.put("\u795e\u7ecf\u79d1", DEPT_NEUROLOGY);
        aliases.put("\u795e\u7ecf\u5185\u79d1\u95e8\u8bca", DEPT_NEUROLOGY);
        aliases.put("\u513f\u5185\u79d1", DEPT_PEDIATRICS);
        aliases.put("\u9aa8\u5916\u79d1", DEPT_ORTHOPEDICS);
        aliases.put("\u773c\u79d1\u95e8\u8bca", DEPT_OPHTHALMOLOGY);
        aliases.put("\u8033\u9f3b\u5589", DEPT_ENT);
        aliases.put("\u8033\u9f3b\u5589\u95e8\u8bca", DEPT_ENT);
        aliases.put("\u76ae\u80a4\u95e8\u8bca", DEPT_DERMATOLOGY);
        aliases.put("\u6d88\u5316\u79d1", DEPT_GASTROENTEROLOGY);
        aliases.put("\u5fc3\u8840\u7ba1\u5185\u79d1", DEPT_CARDIOLOGY);
        aliases.put("\u53d1\u70ed", DEPT_FEVER);
        doctorSchedule.keySet().forEach(department -> aliases.put(department, department));
        return aliases;
    }
}
