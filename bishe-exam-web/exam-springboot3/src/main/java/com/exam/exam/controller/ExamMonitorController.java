package com.exam.exam.controller;

import com.exam.exam.domain.Er;
import com.exam.exam.domain.Eu;
import com.exam.exam.domain.ExamBehaviorLog;
import com.exam.exam.domain.dto.ExamBehaviorReportDTO;
import com.exam.exam.mapper.ExamBehaviorLogMapper;
import com.exam.exam.service.IErService;
import com.exam.exam.service.IEuService;
import com.exam.system.general.core.controller.BaseController;
import com.exam.system.general.core.domain.AjaxResult;
import com.exam.system.general.utils.DateUtils;
import com.exam.system.general.utils.uuid.IdUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 考试行为监控与报告Controller
 */
@RestController
@RequestMapping("/exam")
public class ExamMonitorController extends BaseController {
    private static final int CHEAT_LEAVE_THRESHOLD = 1;

    @Autowired
    private IEuService euService;

    @Autowired
    private IErService erService;

    @Autowired
    private ExamBehaviorLogMapper examBehaviorLogMapper;

    /**
     * 行为上报(计划路径)
     */
    @PostMapping("/behavior/report")
    public AjaxResult reportBehavior(@RequestBody ExamBehaviorReportDTO behaviorDTO) {
        if (behaviorDTO == null || behaviorDTO.getExamId() == null || behaviorDTO.getExamId().isEmpty()) {
            return AjaxResult.error("examId不能为空");
        }
        Long userId = getUserId();
        Eu eu = euService.selectEuByExamIdAndUserId(behaviorDTO.getExamId(), userId);
        if (eu == null) {
            return AjaxResult.error("未找到考试分配记录");
        }

        insertBehaviorLog(behaviorDTO.getExamId(), userId, behaviorDTO.getEventType(), behaviorDTO.getEventPayload());

        if ("LEAVE_PAGE".equals(behaviorDTO.getEventType())) {
            int leaveCount = eu.getLeaveCount() == null ? 0 : eu.getLeaveCount();
            leaveCount++;
            eu.setLeaveCount(leaveCount);
            if (leaveCount >= CHEAT_LEAVE_THRESHOLD) {
                eu.setIsCheat(1);
                eu.setStatus("已终止");
                eu.setCheatReason("离开页面次数达到阈值");
                eu.setScore(0L);
            }
            euService.updateEu(eu);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("euId", eu.getEuId());
        data.put("leaveCount", eu.getLeaveCount());
        data.put("isCheat", eu.getIsCheat());
        data.put("terminated", "已终止".equals(eu.getStatus()));
        data.put("threshold", CHEAT_LEAVE_THRESHOLD);
        return AjaxResult.success(data);
    }

    /**
     * 用户考试报告(计划路径)
     */
    @GetMapping("/report/user/{examId}")
    public AjaxResult getUserExamReport(@PathVariable String examId) {
        Long userId = getUserId();
        Eu eu = euService.selectEuByExamIdAndUserId(examId, userId);
        List<Er> rows = erService.selectErListByExamIdAndUserId(examId, userId);
        Map<String, List<Er>> byDifficulty = rows.stream()
                .collect(Collectors.groupingBy(r -> r.getDifficultyLevel() == null ? "中等" : r.getDifficultyLevel()));

        List<Map<String, Object>> detail = new ArrayList<>();
        for (String level : new String[]{"简单", "中等", "困难"}) {
            List<Er> current = byDifficulty.getOrDefault(level, new ArrayList<>());
            int total = current.size();
            int correct = (int) current.stream().filter(i -> "正确".equals(i.getIsCorrect())).count();
            long lostScore = current.stream()
                    .filter(i -> !"正确".equals(i.getIsCorrect()))
                    .mapToLong(i -> i.getQuestionScore() == null ? 0L : i.getQuestionScore())
                    .sum();

            Map<String, Object> item = new HashMap<>();
            item.put("difficultyLevel", level);
            item.put("questionCount", total);
            item.put("correctCount", correct);
            item.put("accuracy", total == 0 ? 0 : (correct * 100 / total));
            item.put("lostScore", lostScore);
            detail.add(item);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("euId", eu == null ? null : eu.getEuId());
        result.put("score", eu == null ? null : eu.getScore());
        result.put("status", eu == null ? null : eu.getStatus());
        result.put("detail", detail);
        return AjaxResult.success(result);
    }

    private void insertBehaviorLog(String examId, Long userId, String eventType, String payload) {
        ExamBehaviorLog log = new ExamBehaviorLog();
        log.setLogId(IdUtils.fastSimpleUUID());
        log.setExamId(examId);
        log.setUserId(userId);
        log.setEventType(eventType == null ? "UNKNOWN" : eventType);
        log.setEventTime(DateUtils.getNowDate());
        log.setEventPayload(payload);
        examBehaviorLogMapper.insertExamBehaviorLog(log);
    }
}
