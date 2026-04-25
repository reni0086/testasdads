package com.exam.exam.domain;

import com.exam.system.general.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.Date;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExamBehaviorLog extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private String logId;
    private String examId;
    private Long userId;
    private String eventType;
    private Date eventTime;
    private String eventPayload;
}
