package com.atguigu.java.ai.langchain4j.controller;

import com.atguigu.java.ai.langchain4j.dto.DoctorProfileRequest;
import com.atguigu.java.ai.langchain4j.entity.AppUser;
import com.atguigu.java.ai.langchain4j.entity.Appointment;
import com.atguigu.java.ai.langchain4j.entity.ConsultationMessage;
import com.atguigu.java.ai.langchain4j.entity.DoctorProfile;
import com.atguigu.java.ai.langchain4j.entity.MedicalRecord;
import com.atguigu.java.ai.langchain4j.entity.PatientProfile;
import com.atguigu.java.ai.langchain4j.enums.UserRole;
import com.atguigu.java.ai.langchain4j.exception.BusinessException;
import com.atguigu.java.ai.langchain4j.service.AppUserService;
import com.atguigu.java.ai.langchain4j.service.AppointmentService;
import com.atguigu.java.ai.langchain4j.service.AuthService;
import com.atguigu.java.ai.langchain4j.service.ConsultationMessageService;
import com.atguigu.java.ai.langchain4j.service.ConsultationSummaryService;
import com.atguigu.java.ai.langchain4j.service.DoctorProfileService;
import com.atguigu.java.ai.langchain4j.service.MedicalRecordService;
import com.atguigu.java.ai.langchain4j.service.PatientProfileService;
import com.atguigu.java.ai.langchain4j.util.PresentationTextUtils;
import com.atguigu.java.ai.langchain4j.util.TimeUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Tag(name = "医生工作台")
@RestController
@RequestMapping("/doctor")
public class DoctorController {

    private final AuthService authService;
    private final DoctorProfileService doctorProfileService;
    private final AppUserService appUserService;
    private final PatientProfileService patientProfileService;
    private final AppointmentService appointmentService;
    private final MedicalRecordService medicalRecordService;
    private final ConsultationMessageService consultationMessageService;
    private final ConsultationSummaryService consultationSummaryService;

    public DoctorController(
            AuthService authService,
            DoctorProfileService doctorProfileService,
            AppUserService appUserService,
            PatientProfileService patientProfileService,
            AppointmentService appointmentService,
            MedicalRecordService medicalRecordService,
            ConsultationMessageService consultationMessageService,
            ConsultationSummaryService consultationSummaryService
    ) {
        this.authService = authService;
        this.doctorProfileService = doctorProfileService;
        this.appUserService = appUserService;
        this.patientProfileService = patientProfileService;
        this.appointmentService = appointmentService;
        this.medicalRecordService = medicalRecordService;
        this.consultationMessageService = consultationMessageService;
        this.consultationSummaryService = consultationSummaryService;
    }

    @Operation(summary = "医生首页数据")
    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(HttpServletRequest request) {
        AppUser doctor = authService.requireUser(request, UserRole.DOCTOR);
        DoctorProfile profile = sanitizeDoctorProfile(doctorProfileService.getByUserId(doctor.getId()));
        String boundDoctorName = resolveBoundDoctorName(doctor, profile);
        boolean bindingReady = profile != null && StringUtils.hasText(profile.getScheduleDoctorName());

        appointmentService.bindDoctorAppointments(doctor.getId(), boundDoctorName);
        List<Appointment> scopedAppointments = appointmentService.listByDoctorUserId(doctor.getId());

        Set<Long> patientUserIds = new LinkedHashSet<>();
        for (Appointment appointment : scopedAppointments) {
            if (appointment.getPatientUserId() != null) {
                patientUserIds.add(appointment.getPatientUserId());
            }
        }

        List<Map<String, Object>> patientCards = new ArrayList<>();
        for (Long patientUserId : patientUserIds) {
            AppUser patientUser = appUserService.getById(patientUserId);
            if (patientUser == null || authService.parseRole(patientUser.getRole()) != UserRole.PATIENT) {
                continue;
            }

            PatientProfile patientProfile = sanitizePatientProfile(patientProfileService.getByUserId(patientUserId));
            int appointmentCount = appointmentService.listByDoctorUserIdAndPatientUserId(doctor.getId(), patientUserId).size();
            int recordCount = medicalRecordService.listByPatientUserId(patientUserId).size();

            String patientDisplayName = PresentationTextUtils.firstCleanName(
                    patientUser.getDisplayName(),
                    patientProfile == null ? null : patientProfile.getFullName(),
                    patientUser.getUsername()
            );
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("userId", patientUser.getId());
            card.put("displayName", patientDisplayName);
            card.put("fullName", PresentationTextUtils.firstCleanName(
                    patientProfile == null ? null : patientProfile.getFullName(),
                    patientDisplayName,
                    patientUser.getUsername()
            ));
            card.put("currentSymptoms", patientProfile == null ? null : patientProfile.getCurrentSymptoms());
            card.put("appointmentCount", appointmentCount);
            card.put("recordCount", recordCount);
            patientCards.add(card);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("user", buildDoctorUserPayload(doctor, profile));
        response.put("profile", profile);
        response.put("appointments", scopedAppointments);
        response.put("patients", patientCards);
        response.put("boundDoctorName", boundDoctorName);
        response.put("bindingReady", bindingReady);
        response.put("scopeRule", "ONLY_BOUND_SLOTS");
        return response;
    }

    @Operation(summary = "更新医生资料")
    @PutMapping("/profile")
    public Map<String, Object> updateProfile(@RequestBody DoctorProfileRequest requestBody, HttpServletRequest request) {
        AppUser doctor = authService.requireUser(request, UserRole.DOCTOR);
        if (!StringUtils.hasText(requestBody.getScheduleDoctorName())) {
            throw new BusinessException("请填写号源绑定名，医生账号需要通过它和具体号源正式绑定");
        }
        if (!doctorProfileService.isScheduleDoctorNameAvailable(requestBody.getScheduleDoctorName(), doctor.getId())) {
            throw new BusinessException("该号源绑定名已被其他医生使用，请换一个与排班完全一致的姓名");
        }

        DoctorProfile profile = doctorProfileService.getByUserId(doctor.getId());
        if (profile == null) {
            profile = new DoctorProfile();
            profile.setUserId(doctor.getId());
        }

        profile.setFullName(trimToNull(requestBody.getFullName()));
        profile.setScheduleDoctorName(trimToNull(requestBody.getScheduleDoctorName()));
        profile.setDepartment(trimToNull(requestBody.getDepartment()));
        profile.setTitle(trimToNull(requestBody.getTitle()));
        profile.setIntroduction(trimToNull(requestBody.getIntroduction()));
        profile.setUpdatedAt(TimeUtils.now());

        DoctorProfile saved = doctorProfileService.saveOrUpdateProfile(profile);
        appointmentService.bindDoctorAppointments(doctor.getId(), resolveBoundDoctorName(doctor, saved));
        return Map.of("success", true, "message", "医生资料已更新", "profile", sanitizeDoctorProfile(saved));
    }

    @Operation(summary = "查看患者完整信息")
    @GetMapping("/patients/{patientUserId}")
    public Map<String, Object> patientDetail(@PathVariable("patientUserId") Long patientUserId, HttpServletRequest request) {
        AppUser doctor = authService.requireUser(request, UserRole.DOCTOR);
        DoctorProfile doctorProfile = doctorProfileService.getByUserId(doctor.getId());
        String boundDoctorName = resolveBoundDoctorName(doctor, doctorProfile);

        appointmentService.bindDoctorAppointments(doctor.getId(), boundDoctorName);

        AppUser patientUser = appUserService.getById(patientUserId);
        if (patientUser == null || authService.parseRole(patientUser.getRole()) != UserRole.PATIENT) {
            throw new BusinessException("未找到对应患者");
        }

        List<Appointment> scopedAppointments = appointmentService.listByDoctorUserIdAndPatientUserId(doctor.getId(), patientUserId);
        if (scopedAppointments.isEmpty()) {
            throw new BusinessException("你只能查看自己名下号源对应的患者");
        }

        PatientProfile patientProfile = sanitizePatientProfile(patientProfileService.getByUserId(patientUserId));
        List<MedicalRecord> records = medicalRecordService.listByPatientUserId(patientUserId);
        List<ConsultationMessage> messages = consultationMessageService.listRecentByPatient(patientUserId, 12);
        String summary = consultationSummaryService.summarizePatientConsultation(patientProfile, messages);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("patientUser", buildPatientUserPayload(patientUser, patientProfile));
        response.put("profile", patientProfile);
        response.put("appointments", scopedAppointments);
        response.put("records", records);
        response.put("consultationSummary", summary);
        response.put("consultationMessages", reverseMessages(messages));
        response.put("boundDoctorName", boundDoctorName);
        return response;
    }

    private Map<String, Object> buildDoctorUserPayload(AppUser doctor, DoctorProfile profile) {
        Map<String, Object> userPayload = new LinkedHashMap<>();
        userPayload.put("id", doctor.getId());
        userPayload.put("username", doctor.getUsername());
        userPayload.put("displayName", PresentationTextUtils.firstCleanName(
                doctor.getDisplayName(),
                profile == null ? null : profile.getFullName(),
                profile == null ? null : profile.getScheduleDoctorName(),
                doctor.getUsername()
        ));
        userPayload.put("role", doctor.getRole());
        return userPayload;
    }

    private Map<String, Object> buildPatientUserPayload(AppUser patientUser, PatientProfile patientProfile) {
        Map<String, Object> patientUserPayload = new LinkedHashMap<>();
        patientUserPayload.put("id", patientUser.getId());
        patientUserPayload.put("username", patientUser.getUsername());
        patientUserPayload.put("displayName", PresentationTextUtils.firstCleanName(
                patientUser.getDisplayName(),
                patientProfile == null ? null : patientProfile.getFullName(),
                patientUser.getUsername()
        ));
        return patientUserPayload;
    }

    private String resolveBoundDoctorName(AppUser doctor, DoctorProfile profile) {
        String scheduleDoctorName = profile == null ? null : PresentationTextUtils.cleanName(profile.getScheduleDoctorName());
        if (scheduleDoctorName != null) {
            return scheduleDoctorName;
        }
        String fullName = profile == null ? null : PresentationTextUtils.cleanName(profile.getFullName());
        if (fullName != null) {
            return fullName;
        }
        return PresentationTextUtils.cleanName(doctor.getDisplayName());
    }

    private List<ConsultationMessage> reverseMessages(List<ConsultationMessage> messages) {
        List<ConsultationMessage> mutable = messages == null ? Collections.emptyList() : new ArrayList<>(messages);
        Collections.reverse(mutable);
        return mutable;
    }

    private String trimToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private DoctorProfile sanitizeDoctorProfile(DoctorProfile profile) {
        if (profile == null) {
            return null;
        }
        profile.setFullName(PresentationTextUtils.cleanName(profile.getFullName()));
        profile.setScheduleDoctorName(PresentationTextUtils.cleanName(profile.getScheduleDoctorName()));
        profile.setDepartment(PresentationTextUtils.cleanLabel(profile.getDepartment()));
        profile.setTitle(PresentationTextUtils.cleanLabel(profile.getTitle()));
        return profile;
    }

    private PatientProfile sanitizePatientProfile(PatientProfile profile) {
        if (profile == null) {
            return null;
        }
        profile.setFullName(PresentationTextUtils.cleanName(profile.getFullName()));
        return profile;
    }
}
