package com.atguigu.java.ai.langchain4j.controller;

import com.atguigu.java.ai.langchain4j.assistant.XiaozhiAgent;
import com.atguigu.java.ai.langchain4j.bean.ChatForm;
import com.atguigu.java.ai.langchain4j.entity.AppUser;
import com.atguigu.java.ai.langchain4j.entity.ConsultationMessage;
import com.atguigu.java.ai.langchain4j.enums.UserRole;
import com.atguigu.java.ai.langchain4j.service.AuthService;
import com.atguigu.java.ai.langchain4j.service.ConsultationMessageService;
import com.atguigu.java.ai.langchain4j.util.TimeUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@Tag(name = "医伴智答")
@RestController
@RequestMapping("/xiaozhi")
public class XiaozhiController {

    private final XiaozhiAgent xiaozhiAgent;
    private final AuthService authService;
    private final ConsultationMessageService consultationMessageService;

    public XiaozhiController(
            XiaozhiAgent xiaozhiAgent,
            AuthService authService,
            ConsultationMessageService consultationMessageService
    ) {
        this.xiaozhiAgent = xiaozhiAgent;
        this.authService = authService;
        this.consultationMessageService = consultationMessageService;
    }

    @Operation(summary = "对话")
    @PostMapping(value = "/chat", produces = "application/json;charset=utf-8")
    public String chat(@RequestBody ChatForm chatForm, HttpServletRequest request) {
        AppUser user = authService.resolveOptionalUser(request);
        Long memoryId = chatForm.getMemoryId();
        Long patientUserId = null;

        if (user != null && authService.parseRole(user.getRole()) == UserRole.PATIENT) {
            memoryId = authService.ensureMemoryId(user);
            patientUserId = user.getId();
            saveConsultationMessage(patientUserId, memoryId, "user", chatForm.getMessage());
        }

        if (memoryId == null) {
            memoryId = System.currentTimeMillis() * 1000 + (long) (Math.random() * 1000);
        }

        String answer = xiaozhiAgent.chat(memoryId, chatForm.getMessage());
        
        if (patientUserId != null && answer != null && !answer.isEmpty()) {
            saveConsultationMessage(patientUserId, memoryId, "assistant", answer);
        }
        
        return answer;
    }

    private void saveConsultationMessage(Long patientUserId, Long memoryId, String role, String content) {
        ConsultationMessage message = new ConsultationMessage();
        message.setPatientUserId(patientUserId);
        message.setMemoryId(memoryId);
        message.setMessageRole(role);
        message.setContent(content);
        message.setCreatedAt(TimeUtils.now());
        consultationMessageService.save(message);
    }
}
