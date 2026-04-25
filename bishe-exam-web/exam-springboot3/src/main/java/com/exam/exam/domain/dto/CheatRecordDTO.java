package com.exam.exam.domain.dto;

import lombok.Data;
import java.util.Date;

@Data
public class CheatRecordDTO {
    /** 考试用户分配ID */
    private String euId;

    /** 考试ID */
    private String examId;

    /** 考试标题 */
    private String examTitle;

    /** 用户ID */
    private Long userId;

    /** 用户名 */
    private String userName;

    /** 状态 */
    private String status;

    /** 开始考试时间 */
    private Date startTime;

    /** 交卷时间 */
    private Date submitTime;

    /** 考试耗时(秒) */
    private Integer durationSeconds;

    /** 离开页面次数 */
    private Integer leaveCount;

    /** 是否超时：0-否 1-是 */
    private Integer isTimeout;

    /** 是否舞弊：0-否 1-是 */
    private Integer isCheat;

    /** 舞弊原因 */
    private String cheatReason;

    /** 创建时间 */
    private Date createTime;
}
