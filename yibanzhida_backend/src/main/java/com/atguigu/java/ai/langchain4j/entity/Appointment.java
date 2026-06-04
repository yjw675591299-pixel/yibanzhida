package com.atguigu.java.ai.langchain4j.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("appointment")
public class Appointment {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("patient_user_id")
    private Long patientUserId;

    private String username;

    @TableField("id_card")
    private String idCard;

    private String department;

    @TableField("appointment_date")
    private String date;

    @TableField("appointment_time")
    private String time;

    @TableField("doctor_name")
    private String doctorName;

    @TableField("doctor_user_id")
    private Long doctorUserId;

    @TableField("symptom_note")
    private String symptomNote;

    @TableField("created_at")
    private String createdAt;
}
