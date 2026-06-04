package com.atguigu.java.ai.langchain4j.tools;

import com.atguigu.java.ai.langchain4j.entity.Appointment;
import com.atguigu.java.ai.langchain4j.service.AppointmentService;
import com.atguigu.java.ai.langchain4j.util.TimeUtils;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

@Component
public class AppointmentTools {

    private final AppointmentService appointmentService;

    public AppointmentTools(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @Tool(
            name = "预约挂号",
            value = "根据用户提供的姓名、身份证、科室、日期、时段和可选医生信息完成预约。"
    )
    public String bookAppointment(Appointment appointment) {
        var availability = appointmentService.queryAvailability(appointment.getDepartment(), appointment.getDate(), appointment.getTime());
        appointment.setDepartment(availability.department());
        appointment.setTime(availability.time());
        appointment.setDate(appointment.getDate() == null ? null : appointment.getDate().trim());
        Appointment existing = appointmentService.getOne(appointment);
        if (existing != null) {
            return "您在相同科室和时段已经有预约了。";
        }

        String doctorName = appointmentService.assignDoctor(
                appointment.getDepartment(),
                appointment.getDate(),
                appointment.getTime(),
                appointment.getDoctorName()
        );
        if (doctorName == null) {
            return "当前没有可用号源，请尝试更换科室、日期、时段或医生。";
        }

        appointment.setId(null);
        appointment.setDoctorName(doctorName);
        appointment.setCreatedAt(TimeUtils.now());
        if (appointmentService.save(appointment)) {
            return "预约成功，预约科室为" + appointment.getDepartment()
                    + "，日期为" + appointment.getDate()
                    + "，时段为" + appointment.getTime()
                    + "，医生为" + appointment.getDoctorName() + "。";
        }
        return "预约失败，请稍后重试。";
    }

    @Tool(
            name = "取消预约挂号",
            value = "根据用户提供的姓名、身份证、科室、日期和时段取消已有预约。"
    )
    public String cancelAppointment(Appointment appointment) {
        var availability = appointmentService.queryAvailability(appointment.getDepartment(), appointment.getDate(), appointment.getTime());
        appointment.setDepartment(availability.department());
        appointment.setTime(availability.time());
        appointment.setDate(appointment.getDate() == null ? null : appointment.getDate().trim());
        Appointment existing = appointmentService.getOne(appointment);
        if (existing == null) {
            return "您没有匹配的预约记录，请核对预约信息。";
        }
        if (appointmentService.removeById(existing.getId())) {
            return "取消预约成功。";
        }
        return "取消预约失败，请稍后重试。";
    }

    @Tool(
            name = "查询是否有号源",
            value = "根据科室、日期、时段和可选医生名称查询当前是否还有剩余号源。"
    )
    public boolean queryDepartment(
            @P(value = "科室名称") String name,
            @P(value = "日期") String date,
            @P(value = "时间，可选值：上午、下午") String time,
            @P(value = "医生名称", required = false) String doctorName
    ) {
        return appointmentService.hasAvailability(name, date, time, doctorName);
    }
}
