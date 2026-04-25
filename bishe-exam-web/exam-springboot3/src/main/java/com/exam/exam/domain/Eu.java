package com.exam.exam.domain;

import com.exam.system.general.annotation.Excel;
import com.exam.system.general.core.domain.BaseEntity;
import lombok.*;
import java.util.Date;

/**
 * 考试用户分配对象 eu
 *
 * @author huacai
 * @date 2025-09-29
 */
@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Eu extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 考试用户分配ID */
    private String euId;

    /** 考试ID */
    @Excel(name = "考试ID")
    private String examId;

    /** 题目总数 */
    @Excel(name = "题目总数")
    private Long questionCount;

    /** 正确题数 */
    @Excel(name = "正确题数")
    private Long correctCount;

    /** 得分 */
    @Excel(name = "得分")
    private Long score;

    /** 状态 */
    @Excel(name = "状态")
    private String status;

    /** 开始考试时间 */
    private Date startTime;

    /** 交卷时间 */
    private Date submitTime;

    /** 耗时(秒) */
    private Integer durationSeconds;

    /** 离开页面次数 */
    private Integer leaveCount;

    /** 是否超时 */
    private Integer isTimeout;

    /** 是否舞弊 */
    private Integer isCheat;

    /** 舞弊原因 */
    private String cheatReason;

    /** 用户ID */
    @Excel(name = "用户ID")
    private Long userId;

    /** 考试标题 */
    private String title;

    /** 考试时长 */
    private String time;

    /** 及格分 */
    private String passScore;

    /** 总分 */
    private String totalScore;

    /** 用户名 */
    private String userName;
}
