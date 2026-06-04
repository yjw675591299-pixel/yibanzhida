package com.atguigu.java.ai.langchain4j.controller;

import com.atguigu.java.ai.langchain4j.dto.MedicalRecordAnalysisResult;
import com.atguigu.java.ai.langchain4j.dto.MedicalRecordUploadResponse;
import com.atguigu.java.ai.langchain4j.dto.PatientAppointmentRequest;
import com.atguigu.java.ai.langchain4j.dto.PatientProfileRequest;
import com.atguigu.java.ai.langchain4j.entity.AppUser;
import com.atguigu.java.ai.langchain4j.entity.Appointment;
import com.atguigu.java.ai.langchain4j.entity.ConsultationMessage;
import com.atguigu.java.ai.langchain4j.entity.MedicalRecord;
import com.atguigu.java.ai.langchain4j.entity.PatientProfile;
import com.atguigu.java.ai.langchain4j.enums.UserRole;
import com.atguigu.java.ai.langchain4j.exception.BusinessException;
import com.atguigu.java.ai.langchain4j.service.AppointmentService;
import com.atguigu.java.ai.langchain4j.service.AuthService;
import com.atguigu.java.ai.langchain4j.service.ConsultationMessageService;
import com.atguigu.java.ai.langchain4j.service.ConsultationSummaryService;
import com.atguigu.java.ai.langchain4j.service.MedicalImageStorageService;
import com.atguigu.java.ai.langchain4j.service.MedicalRecordAnalysisService;
import com.atguigu.java.ai.langchain4j.service.MedicalRecordService;
import com.atguigu.java.ai.langchain4j.service.PatientProfileService;
import com.atguigu.java.ai.langchain4j.util.PresentationTextUtils;
import com.atguigu.java.ai.langchain4j.util.TimeUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "患者工作台")
@RestController
@RequestMapping("/patient")
public class PatientController {

    private final AuthService authService;
    private final PatientProfileService patientProfileService;
    private final AppointmentService appointmentService;
    private final MedicalRecordService medicalRecordService;
    private final MedicalImageStorageService medicalImageStorageService;
    private final MedicalRecordAnalysisService medicalRecordAnalysisService;
    private final ConsultationMessageService consultationMessageService;
    private final ConsultationSummaryService consultationSummaryService;

    public PatientController(
            AuthService authService,
            PatientProfileService patientProfileService,
            AppointmentService appointmentService,
            MedicalRecordService medicalRecordService,
            MedicalImageStorageService medicalImageStorageService,
            MedicalRecordAnalysisService medicalRecordAnalysisService,
            ConsultationMessageService consultationMessageService,
            ConsultationSummaryService consultationSummaryService
    ) {
        this.authService = authService;
        this.patientProfileService = patientProfileService;
        this.appointmentService = appointmentService;
        this.medicalRecordService = medicalRecordService;
        this.medicalImageStorageService = medicalImageStorageService;
        this.medicalRecordAnalysisService = medicalRecordAnalysisService;
        this.consultationMessageService = consultationMessageService;
        this.consultationSummaryService = consultationSummaryService;
    }

    @Operation(summary = "患者首页数据")
    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(HttpServletRequest request) {
        AppUser user = authService.requireUser(request, UserRole.PATIENT);
        PatientProfile profile = sanitizePatientProfile(patientProfileService.getByUserId(user.getId()));
        List<Appointment> appointments = appointmentService.listByPatientUserId(user.getId());
        List<MedicalRecord> records = medicalRecordService.listByPatientUserId(user.getId());
        List<ConsultationMessage> messages = consultationMessageService.listRecentByPatient(user.getId(), 12);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("user", buildUserPayload(user, profile));
        response.put("profile", profile);
        response.put("appointments", appointments);
        response.put("records", records);
        response.put("consultationMessages", reverseMessages(messages));
        response.put("consultationSummary", consultationSummaryService.summarizePatientConsultation(profile, messages));
        return response;
    }

    @Operation(summary = "更新患者资料")
    @PutMapping("/profile")
    public Map<String, Object> updateProfile(@RequestBody PatientProfileRequest requestBody, HttpServletRequest request) {
        AppUser user = authService.requireUser(request, UserRole.PATIENT);
        PatientProfile profile = patientProfileService.getByUserId(user.getId());
        if (profile == null) {
            profile = new PatientProfile();
            profile.setUserId(user.getId());
        }

        profile.setFullName(trimToNull(requestBody.getFullName()));
        profile.setPhone(trimToNull(requestBody.getPhone()));
        profile.setGender(trimToNull(requestBody.getGender()));
        profile.setAge(requestBody.getAge());
        profile.setIdCard(trimToNull(requestBody.getIdCard()));
        profile.setEmergencyContact(trimToNull(requestBody.getEmergencyContact()));
        profile.setBloodType(trimToNull(requestBody.getBloodType()));
        profile.setAllergies(trimToNull(requestBody.getAllergies()));
        profile.setChronicConditions(trimToNull(requestBody.getChronicConditions()));
        profile.setMedicalHistory(trimToNull(requestBody.getMedicalHistory()));
        profile.setCurrentSymptoms(trimToNull(requestBody.getCurrentSymptoms()));
        profile.setUpdatedAt(TimeUtils.now());

        PatientProfile saved = patientProfileService.saveOrUpdateProfile(profile);
        return Map.of("success", true, "message", "资料已更新", "profile", sanitizePatientProfile(saved));
    }

    @Operation(summary = "查询我的预约")
    @GetMapping("/appointments")
    public List<Appointment> myAppointments(HttpServletRequest request) {
        AppUser user = authService.requireUser(request, UserRole.PATIENT);
        return appointmentService.listByPatientUserId(user.getId());
    }

    @Operation(summary = "患者创建预约")
    @PostMapping("/appointments")
    public Map<String, Object> createAppointment(@RequestBody PatientAppointmentRequest requestBody, HttpServletRequest request) {
        AppUser user = authService.requireUser(request, UserRole.PATIENT);
        PatientProfile profile = patientProfileService.getByUserId(user.getId());
        if (profile == null || !hasText(profile.getFullName()) || !hasText(profile.getIdCard())) {
            throw new BusinessException("请先完善患者姓名和身份证号，再进行预约");
        }

        Appointment appointment = new Appointment();
        appointment.setPatientUserId(user.getId());
        appointment.setUsername(profile.getFullName().trim());
        appointment.setIdCard(profile.getIdCard().trim());
        appointment.setDepartment(trimToNull(requestBody.getDepartment()));
        appointment.setDate(trimToNull(requestBody.getDate()));
        appointment.setTime(trimToNull(requestBody.getTime()));
        appointment.setSymptomNote(trimToNull(requestBody.getSymptomNote()));

        var availability = appointmentService.queryAvailability(
                requestBody.getDepartment(),
                requestBody.getDate(),
                requestBody.getTime()
        );
        appointment.setDepartment(availability.department());
        appointment.setTime(availability.time());

        Appointment duplicate = appointmentService.getOne(appointment);
        if (duplicate != null) {
            throw new BusinessException("你在相同科室和时段已经有预约了");
        }

        String doctorName = appointmentService.assignDoctor(
                appointment.getDepartment(),
                appointment.getDate(),
                appointment.getTime(),
                requestBody.getDoctorName()
        );
        if (doctorName == null) {
            throw new BusinessException("当前号源已满，请更换日期、时段或医生");
        }

        appointment.setDoctorName(doctorName);
        appointment.setDoctorUserId(appointmentService.resolveDoctorUserId(doctorName));
        appointment.setCreatedAt(TimeUtils.now());
        appointmentService.save(appointment);
        return Map.of("success", true, "message", "预约成功", "appointment", appointment);
    }

    @Operation(summary = "患者取消预约")
    @DeleteMapping("/appointments/{id}")
    public Map<String, Object> cancelAppointment(@PathVariable("id") Long id, HttpServletRequest request) {
        AppUser user = authService.requireUser(request, UserRole.PATIENT);
        Appointment appointment = appointmentService.getById(id);
        if (appointment == null || !user.getId().equals(appointment.getPatientUserId())) {
            throw new BusinessException("未找到对应预约记录");
        }
        appointmentService.removeById(id);
        return Map.of("success", true, "message", "取消预约成功");
    }

    @Operation(summary = "上传电子病历")
    @PostMapping(value = "/records/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> uploadRecord(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description,
            HttpServletRequest request
    ) {
        AppUser user = authService.requireUser(request, UserRole.PATIENT);
        MedicalRecordUploadResponse upload = medicalImageStorageService.uploadPatientRecord(file, user.getId(), description);
        MedicalRecordAnalysisResult analysis = medicalRecordAnalysisService.analyzeRecord(file, description);

        MedicalRecord record = new MedicalRecord();
        record.setPatientUserId(user.getId());
        record.setFileName(upload.fileName());
        record.setFileUrl(upload.fileUrl());
        record.setStorageProvider(upload.storageProvider());
        record.setPublicId(upload.publicId());
        record.setFileType(analysis.fileType());
        record.setAnalysisStatus(analysis.analysisStatus());
        record.setExtractedText(analysis.extractedText());
        record.setAiSummary(analysis.aiSummary());
        record.setDescription(trimToNull(description));
        record.setUploadedAt(TimeUtils.now());
        medicalRecordService.save(record);

        return Map.of(
                "success", true,
                "message", buildUploadMessage(analysis),
                "record", record
        );
    }

    @Operation(summary = "查询我的病历")
    @GetMapping("/records")
    public List<MedicalRecord> myRecords(HttpServletRequest request) {
        AppUser user = authService.requireUser(request, UserRole.PATIENT);
        return medicalRecordService.listByPatientUserId(user.getId());
    }

    @Operation(summary = "AI 咨询摘要")
    @GetMapping("/consultation-summary")
    public Map<String, Object> consultationSummary(HttpServletRequest request) {
        AppUser user = authService.requireUser(request, UserRole.PATIENT);
        PatientProfile profile = patientProfileService.getByUserId(user.getId());
        List<ConsultationMessage> messages = consultationMessageService.listRecentByPatient(user.getId(), 12);
        return Map.of(
                "success", true,
                "summary", consultationSummaryService.summarizePatientConsultation(profile, messages),
                "messages", reverseMessages(messages)
        );
    }

    private Map<String, Object> buildUserPayload(AppUser user, PatientProfile profile) {
        Map<String, Object> userPayload = new LinkedHashMap<>();
        userPayload.put("id", user.getId());
        userPayload.put("username", user.getUsername());
        userPayload.put("displayName", PresentationTextUtils.firstCleanName(
                user.getDisplayName(),
                profile == null ? null : profile.getFullName(),
                user.getUsername()
        ));
        userPayload.put("role", user.getRole());
        userPayload.put("memoryId", user.getMemoryId());
        return userPayload;
    }

    private List<ConsultationMessage> reverseMessages(List<ConsultationMessage> messages) {
        List<ConsultationMessage> mutable = messages == null ? Collections.emptyList() : new ArrayList<>(messages);
        Collections.reverse(mutable);
        return mutable;
    }

    private PatientProfile sanitizePatientProfile(PatientProfile profile) {
        if (profile == null) {
            return null;
        }
        profile.setFullName(PresentationTextUtils.cleanName(profile.getFullName()));
        return profile;
    }

    private String buildUploadMessage(MedicalRecordAnalysisResult analysis) {
        if (analysis == null) {
            return "电子病历上传成功";
        }
        return switch (analysis.analysisStatus()) {
            case "TEXT_EXTRACTED", "OCR_COMPLETED", "MIXED_EXTRACTION", "PARTIAL_TEXT" -> "电子病历上传成功，已生成提取摘要";
            case "NO_TEXT_DETECTED" -> "电子病历上传成功，但暂未识别到清晰文本";
            default -> "电子病历上传成功，自动解析暂时不可用";
        };
    }

    private String trimToNull(String value) {
        return hasText(value) ? value.trim() : null;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
