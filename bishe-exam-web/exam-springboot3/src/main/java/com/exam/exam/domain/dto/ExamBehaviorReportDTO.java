package com.exam.exam.domain.dto;

import lombok.Data;

@Data
public class ExamBehaviorReportDTO {
    private String examId;
    private String eventType;
    private String eventPayload;
}
