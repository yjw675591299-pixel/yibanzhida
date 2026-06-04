package com.atguigu.java.ai.langchain4j.service;

import com.atguigu.java.ai.langchain4j.dto.AuthLoginRequest;
import com.atguigu.java.ai.langchain4j.dto.AuthRegisterRequest;
import com.atguigu.java.ai.langchain4j.entity.AppUser;
import com.atguigu.java.ai.langchain4j.entity.DoctorProfile;
import com.atguigu.java.ai.langchain4j.entity.PatientProfile;
import com.atguigu.java.ai.langchain4j.entity.UserSession;
import com.atguigu.java.ai.langchain4j.enums.UserRole;
import com.atguigu.java.ai.langchain4j.exception.BusinessException;
import com.atguigu.java.ai.langchain4j.util.PresentationTextUtils;
import com.atguigu.java.ai.langchain4j.util.TimeUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final AppUserService appUserService;
    private final UserSessionService userSessionService;
    private final PatientProfileService patientProfileService;
    private final DoctorProfileService doctorProfileService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(
            AppUserService appUserService,
            UserSessionService userSessionService,
            PatientProfileService patientProfileService,
            DoctorProfileService doctorProfileService
    ) {
        this.appUserService = appUserService;
        this.userSessionService = userSessionService;
        this.patientProfileService = patientProfileService;
        this.doctorProfileService = doctorProfileService;
    }

    public Map<String, Object> register(AuthRegisterRequest request) {
        validateRegisterRequest(request);
        if (appUserService.findByUsername(request.getUsername().trim()) != null) {
            throw new BusinessException("用户名已存在，请更换一个");
        }

        UserRole role = parseRole(request.getRole());
        if (role == UserRole.DOCTOR
                && !doctorProfileService.isScheduleDoctorNameAvailable(request.getScheduleDoctorName(), null)) {
            throw new BusinessException("该号源绑定名已被其他医生使用，请填写唯一的排班姓名");
        }

        AppUser user = new AppUser();
        user.setUsername(request.getUsername().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword().trim()));
        user.setRole(role.name());
        user.setDisplayName(resolveDisplayName(request.getDisplayName(), request.getFullName(), request.getUsername()));
        user.setMemoryId(generateMemoryId());
        user.setCreatedAt(TimeUtils.now());
        appUserService.save(user);

        if (role == UserRole.PATIENT) {
            PatientProfile patientProfile = new PatientProfile();
            patientProfile.setUserId(user.getId());
            patientProfile.setFullName(resolveDisplayName(request.getFullName(), request.getDisplayName(), request.getUsername()));
            patientProfile.setPhone(trimToNull(request.getPhone()));
            patientProfile.setUpdatedAt(TimeUtils.now());
            patientProfileService.save(patientProfile);
        } else {
            DoctorProfile doctorProfile = new DoctorProfile();
            doctorProfile.setUserId(user.getId());
            doctorProfile.setFullName(resolveDisplayName(request.getFullName(), request.getDisplayName(), request.getUsername()));
            doctorProfile.setScheduleDoctorName(request.getScheduleDoctorName().trim());
            doctorProfile.setDepartment(trimToNull(request.getDepartment()));
            doctorProfile.setTitle(trimToNull(request.getTitle()));
            doctorProfile.setUpdatedAt(TimeUtils.now());
            doctorProfileService.save(doctorProfile);
        }

        return buildSessionResponse(createSession(user), user);
    }

    public Map<String, Object> login(AuthLoginRequest request) {
        if (!StringUtils.hasText(request.getUsername()) || !StringUtils.hasText(request.getPassword())) {
            throw new BusinessException("请输入用户名和密码");
        }
        UserRole expectedRole = parseOptionalRole(request.getRole());
        AppUser user = resolveLoginUser(request.getUsername().trim(), expectedRole);
        if (user == null || !passwordEncoder.matches(request.getPassword().trim(), user.getPasswordHash())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (expectedRole != null) {
            UserRole actualRole = parseRole(user.getRole());
            if (expectedRole != actualRole) {
                throw new BusinessException(expectedRole == UserRole.DOCTOR
                        ? "该账号不是医生账号"
                        : "该账号不是患者账号");
            }
        }
        return buildSessionResponse(createSession(user), user);
    }

    public Map<String, Object> me(HttpServletRequest request) {
        AppUser user = requireUser(request);
        return buildSessionResponse(null, user);
    }

    public void logout(HttpServletRequest request) {
        String token = resolveToken(request);
        if (!StringUtils.hasText(token)) {
            return;
        }
        userSessionService.remove(new LambdaQueryWrapper<UserSession>().eq(UserSession::getToken, token));
    }

    public AppUser requireUser(HttpServletRequest request, UserRole... roles) {
        AppUser user = (AppUser) request.getAttribute("currentUser");
        if (user == null) {
            throw new BusinessException("请先登录");
        }
        if (roles != null && roles.length > 0) {
            UserRole currentRole = parseRole(user.getRole());
            for (UserRole role : roles) {
                if (role == currentRole) {
                    return user;
                }
            }
            throw new BusinessException("当前账号没有权限访问该功能");
        }
        return user;
    }

    public AppUser resolveOptionalUser(HttpServletRequest request) {
        String token = resolveToken(request);
        if (!StringUtils.hasText(token)) {
            return null;
        }
        UserSession session = userSessionService.findByToken(token);
        if (session == null) {
            return null;
        }
        return appUserService.getById(session.getUserId());
    }

    public Long ensureMemoryId(AppUser user) {
        if (user.getMemoryId() != null) {
            return user.getMemoryId();
        }
        user.setMemoryId(generateMemoryId());
        appUserService.updateById(user);
        return user.getMemoryId();
    }

    public UserRole parseRole(String role) {
        try {
            return UserRole.valueOf(role == null ? "" : role.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("角色只能是 PATIENT 或 DOCTOR");
        }
    }

    private void validateRegisterRequest(AuthRegisterRequest request) {
        if (!StringUtils.hasText(request.getUsername())) {
            throw new BusinessException("用户名不能为空");
        }
        if (!StringUtils.hasText(request.getPassword()) || request.getPassword().trim().length() < 6) {
            throw new BusinessException("密码至少需要 6 位");
        }
        UserRole role = parseRole(request.getRole());
        if (role == UserRole.DOCTOR && !StringUtils.hasText(request.getDepartment())) {
            throw new BusinessException("医生注册时请填写科室");
        }
        if (role == UserRole.DOCTOR && !StringUtils.hasText(request.getScheduleDoctorName())) {
            throw new BusinessException("医生注册时请填写号源绑定名，用于和具体排班正式绑定");
        }
    }

    private UserRole parseOptionalRole(String role) {
        return StringUtils.hasText(role) ? parseRole(role) : null;
    }

    private AppUser resolveLoginUser(String loginIdentity, UserRole expectedRole) {
        AppUser directUser = appUserService.findByUsername(loginIdentity);
        if (directUser != null && (expectedRole == null || parseRole(directUser.getRole()) == expectedRole || expectedRole != UserRole.DOCTOR)) {
            return directUser;
        }
        if (expectedRole == UserRole.DOCTOR) {
            AppUser doctorByName = resolveDoctorUserByName(loginIdentity);
            if (doctorByName != null) {
                return doctorByName;
            }
        }
        return directUser;
    }

    private AppUser resolveDoctorUserByName(String loginIdentity) {
        List<DoctorProfile> candidates = doctorProfileService.findLoginCandidatesByName(loginIdentity);
        if (candidates.isEmpty()) {
            return null;
        }
        if (candidates.size() > 1) {
            throw new BusinessException("存在多个同名医生，请改用用户名登录");
        }
        DoctorProfile candidate = candidates.get(0);
        AppUser user = appUserService.getById(candidate.getUserId());
        if (user == null || parseRole(user.getRole()) != UserRole.DOCTOR) {
            return null;
        }
        return user;
    }

    private UserSession createSession(AppUser user) {
        UserSession session = new UserSession();
        session.setUserId(user.getId());
        session.setToken(UUID.randomUUID().toString().replace("-", ""));
        session.setCreatedAt(TimeUtils.now());
        session.setExpiresAt(LocalDateTime.now().plusDays(7).toString());
        userSessionService.save(session);
        return session;
    }

    private Map<String, Object> buildSessionResponse(UserSession session, AppUser user) {
        UserRole role = parseRole(user.getRole());
        PatientProfile patientProfile = null;
        DoctorProfile doctorProfile = null;
        if (role == UserRole.PATIENT) {
            patientProfile = sanitizePatientProfile(patientProfileService.getByUserId(user.getId()));
        } else {
            doctorProfile = sanitizeDoctorProfile(doctorProfileService.getByUserId(user.getId()));
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        if (session != null) {
            response.put("token", session.getToken());
        }
        response.put("user", buildUserPayload(user, patientProfile, doctorProfile));
        if (role == UserRole.PATIENT) {
            response.put("patientProfile", patientProfile);
        } else {
            response.put("doctorProfile", doctorProfile);
        }
        return response;
    }

    private Map<String, Object> buildUserPayload(AppUser user, PatientProfile patientProfile, DoctorProfile doctorProfile) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", user.getId());
        payload.put("username", user.getUsername());
        payload.put("role", user.getRole());
        payload.put(
                "displayName",
                PresentationTextUtils.firstCleanName(
                        user.getDisplayName(),
                        doctorProfile == null ? null : doctorProfile.getFullName(),
                        patientProfile == null ? null : patientProfile.getFullName(),
                        doctorProfile == null ? null : doctorProfile.getScheduleDoctorName(),
                        user.getUsername()
                )
        );
        payload.put("memoryId", user.getMemoryId());
        return payload;
    }

    private String resolveToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")) {
            return authorization.substring(7).trim();
        }
        String token = request.getHeader("X-Auth-Token");
        return StringUtils.hasText(token) ? token.trim() : null;
    }

    private Long generateMemoryId() {
        return System.currentTimeMillis() * 1000 + (long) (Math.random() * 1000);
    }

    private String resolveDisplayName(String primary, String secondary, String fallback) {
        String result = trimToNull(primary);
        if (result == null) {
            result = trimToNull(secondary);
        }
        return result == null ? fallback.trim() : result;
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

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
