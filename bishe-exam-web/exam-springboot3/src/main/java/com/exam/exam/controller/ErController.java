package com.exam.exam.controller;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.exam.exam.domain.Eq;
import com.exam.exam.domain.Exam;
import com.exam.exam.domain.ExamBehaviorLog;
import com.exam.exam.domain.Eu;
import com.exam.exam.domain.Questions;
import com.exam.exam.domain.dto.CompleteExamDTO;
import com.exam.exam.domain.dto.ExamBehaviorReportDTO;
import com.exam.exam.mapper.ExamBehaviorLogMapper;
import com.exam.exam.service.*;
import com.exam.system.general.utils.DateUtils;
import com.exam.system.general.utils.uuid.IdUtils;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.exam.system.general.core.controller.BaseController;
import com.exam.system.general.core.domain.AjaxResult;

import java.io.InputStream;

import org.springframework.web.multipart.MultipartFile;
import com.exam.exam.domain.Er;
import com.exam.system.general.utils.poi.ExcelUtil;
import com.exam.system.general.core.page.TableDataInfo;

/**
 * 考试结果Controller
 *
 * @author huacai
 * @date 2025-09-30
 */
@RestController
@RequestMapping("/exam/er")
public class ErController extends BaseController {
    private static final int CHEAT_LEAVE_THRESHOLD = 1;

    @Autowired
    private IErService erService;

    @Autowired
    private IQuestionsService questionsService;

    @Autowired
    private IEqService eqService;

    @Autowired
    private IEuService euService;

    @Autowired
    private IExamService examService;

    @Autowired
    private ExamBehaviorLogMapper examBehaviorLogMapper;

    /**
     * 查询考试结果列表
     */
    @GetMapping("/list")
    public TableDataInfo list(Er er) {
        startPage();
        List<Er> list = erService.selectErList(er);
        return getDataTable(list);
    }

    /**
     * 导出考试结果列表
     */
    @PostMapping("/export")
    public void export(HttpServletResponse response, Er er) {
        List<Er> list = erService.selectErList(er);
        ExcelUtil<Er> util = new ExcelUtil<Er>(Er. class);
        util.exportExcel(response, list, "考试结果数据");
    }

    /**
     * 下载模板
     */
    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response) {
        ExcelUtil<Er> util = new ExcelUtil<Er>(Er. class);
        util.importTemplateExcel(response, "考试结果数据");
    }

    /**
     * 导入数据
     */
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file) throws Exception {
        ExcelUtil<Er> util = new ExcelUtil<Er>(Er. class);
        InputStream inputStream = file.getInputStream();
        List<Er> list = util.importExcel(inputStream);
        inputStream.close();
        int count = erService.batchInsertEr(list);
        return AjaxResult.success("导入成功" + count + "条信息！");
    }

    /**
     * 获取考试结果详细信息
     */
    @GetMapping(value = "/{erId}")
    public AjaxResult getInfo(@PathVariable("erId") String erId) {
        return success(erService.selectErByErId(erId));
    }

    /**
     * 新增考试结果
     */
    @PostMapping
    public AjaxResult add(@RequestBody Er er) {
        return toAjax(erService.insertEr(er));
    }

    /**
     * 修改考试结果
     */
    @PutMapping
    public AjaxResult edit(@RequestBody Er er) {
        return toAjax(erService.updateEr(er));
    }

    /**
     * 删除考试结果
     */
    @DeleteMapping("/{erIds}")
    public AjaxResult remove(@PathVariable String[] erIds) {
        return toAjax(erService.deleteErByErIds(erIds));
    }

    /**
     * 完成考试
     */
    @PostMapping("/completeExam")
    public AjaxResult completeExam(@RequestBody List<CompleteExamDTO> completeExamDTO) {
        if (completeExamDTO == null || completeExamDTO.isEmpty()) {
            return AjaxResult.error("答题数据不能为空");
        }

        String examId = completeExamDTO.get(0).getExamId();
        Long userId = getUserId();
        Eu eu = euService.selectEuByExamIdAndUserId(examId, userId);
        if (eu == null) {
            return AjaxResult.error("未找到考试分配记录");
        }
        if ("已终止".equals(eu.getStatus())) {
            return AjaxResult.error("考试已终止，不能重复交卷");
        }

        Date now = DateUtils.getNowDate();
        BigDecimal examHours = examService.selectExamByExamId(examId).getTime();
        long examDurationSeconds = examHours == null
                ? Long.MAX_VALUE
                : examHours.multiply(BigDecimal.valueOf(3600)).longValue();
        int durationSeconds = 0;
        boolean timeout = false;
        if (eu.getStartTime() != null) {
            durationSeconds = (int) ((now.getTime() - eu.getStartTime().getTime()) / 1000);
            timeout = durationSeconds > examDurationSeconds;
        }

        //统计正确题数
        int correctCount = 0;
        //得分
        int totalScore = 0;

        List<Er> examResults = new ArrayList<>();

        //拿到每一个答题结果
        for (CompleteExamDTO examDTO : completeExamDTO) {
            //创建考试结果对象
            Er er = new Er();
            er.setErId(IdUtils.fastSimpleUUID());
            er.setExamId(examDTO.getExamId());
            er.setQuestionId(examDTO.getQuestionId());
            er.setUserAnswer(examDTO.getUserAnswer());

            //查询题目的正确答案
            Questions question = questionsService.selectQuestionsByQuestionId(examDTO.getQuestionId());
            if (question != null) {
                er.setCorrectAnswer(question.getAnswer());

                //判断答案是否正确
                if (question.getAnswer().equals(examDTO.getUserAnswer())) {
                    er.setIsCorrect("正确");
                    correctCount++;
                } else {
                    er.setIsCorrect("错误");
                }
            }

            //查询题目分数
            Eq eqQuery = new Eq();
            eqQuery.setExamId(examDTO.getExamId());
            eqQuery.setQuestionId(examDTO.getQuestionId());
            List<Eq> eqList = eqService.selectEqList(eqQuery);
            if (eqList != null && !eqList.isEmpty()) {
                Eq eq = eqList.get(0);
                Long questionScore = eq.getScore();
                //如果答对了, 就加上这道题的分数
                if ("正确".equals(er.getIsCorrect())) {
                    totalScore += questionScore;
                }
            }
            //获取当前用户ID
            er.setUserId(getUserId());
            examResults.add(er);
        }

        //批量保存考试结果
        if (!examResults.isEmpty()) {
            erService.batchInsertEr(examResults);
        }

        //返回包括正确题数、总分和euId的结果
        String euId = eu.getEuId();
        HashMap<String, Object> result = new HashMap<>();
        result.put("correctCount", correctCount);
        result.put("totalScore", totalScore);
        result.put("euId", euId);


        //为考试用户分配表赋值

        //查询该考试的及格分
        Long passScore = examService.selectExamByExamId(examId).getPassScore();

        //修改对应的考试用户分配表
        Eu updateEu = new Eu();
        updateEu.setEuId(euId);
        updateEu.setCorrectCount((long) correctCount);
        updateEu.setScore((long) totalScore);
        if (totalScore < passScore) {
            updateEu.setStatus("考试未通过");
        } else {
            updateEu.setStatus("考试通过");
        }
        if (timeout) {
            updateEu.setIsTimeout(1);
            updateEu.setStatus("已终止");
        }
        updateEu.setSubmitTime(now);
        updateEu.setDurationSeconds(durationSeconds);
        euService.updateEu(updateEu);

        insertBehaviorLog(examId, userId, timeout ? "TIMEOUT_SUBMIT" : "SUBMIT_EXAM", null);

        return success(result);
    }

    /**
     * 根据考试ID和用户ID查询考试结果列表
     */
    @GetMapping("/selectErListByExamIdAndUserId/{examId}")
    public AjaxResult selectErListByExamIdAndUserId(@PathVariable String examId) {
        Long userId = getUserId();
        return success(erService.selectErListByExamIdAndUserId(examId, userId));
    }

    /**
     * 行为上报(离开页面、防作弊)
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
        return success(data);
    }

    /**
     * 用户考试报告(按难度统计 + 题型统计 + AI总结)
     */
    @GetMapping("/report/user/{examId}")
    public AjaxResult getUserExamReport(@PathVariable String examId) {
        Long userId = getUserId();
        Eu eu = euService.selectEuByExamIdAndUserId(examId, userId);
        List<Er> rows = erService.selectErListByExamIdAndUserId(examId, userId);

        if (rows == null || rows.isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("euId", eu == null ? null : eu.getEuId());
            result.put("score", eu == null ? null : eu.getScore());
            result.put("status", eu == null ? null : eu.getStatus());
            result.put("detail", new ArrayList<>());
            result.put("typeDetail", new ArrayList<>());
            result.put("summary", "");
            result.put("studyTips", new ArrayList<>());
            return success(result);
        }

        // ── 1. 按难度分组统计 ──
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

        // ── 2. 按题型分组统计 ──
        Map<String, List<Er>> byType = rows.stream()
                .collect(Collectors.groupingBy(r -> r.getType() == null ? "未知" : r.getType()));

        List<Map<String, Object>> typeDetail = new ArrayList<>();
        for (String type : new String[]{"单选题", "多选题", "判断题"}) {
            List<Er> current = byType.getOrDefault(type, new ArrayList<>());
            int total = current.size();
            int correct = (int) current.stream().filter(i -> "正确".equals(i.getIsCorrect())).count();
            long lostScore = current.stream()
                    .filter(i -> !"正确".equals(i.getIsCorrect()))
                    .mapToLong(i -> i.getQuestionScore() == null ? 0L : i.getQuestionScore())
                    .sum();

            Map<String, Object> item = new HashMap<>();
            item.put("questionType", type);
            item.put("questionCount", total);
            item.put("correctCount", correct);
            item.put("accuracy", total == 0 ? 0 : (correct * 100 / total));
            item.put("lostScore", lostScore);
            typeDetail.add(item);
        }

        // ── 3. 计算总体指标 ──
        int totalQuestions = rows.size();
        int totalCorrect = (int) rows.stream().filter(i -> "正确".equals(i.getIsCorrect())).count();
        int totalAccuracy = totalQuestions == 0 ? 0 : (totalCorrect * 100 / totalQuestions);
        Long userScore = eu == null ? 0L : eu.getScore();
        Long passScore = 0L;
        Exam exam = examService.selectExamByExamId(examId);
        if (exam != null && exam.getPassScore() != null) {
            passScore = exam.getPassScore();
        }
        boolean passed = userScore >= passScore;

        // ── 4. AI 风格总结 ──
        StringBuilder summary = new StringBuilder();
        if (passed) {
            if (totalAccuracy >= 90) {
                summary.append("你本次考试成绩优秀，正确率达到").append(totalAccuracy).append("%！");
            } else if (totalAccuracy >= 75) {
                summary.append("本次考试表现良好，达到了及格要求。");
            } else {
                summary.append("恭喜你通过了本次考试，继续保持！");
            }
        } else {
            if (totalAccuracy < 40) {
                summary.append("本次考试成绩不理想，建议系统复习相关知识点后再尝试。");
            } else {
                summary.append("本次考试未通过，建议针对薄弱知识点加强练习。");
            }
        }

        // 分析薄弱项
        int weakestCount = 0;
        StringBuilder weakness = new StringBuilder();
        for (Map<String, Object> d : detail) {
            int acc = (Integer) d.get("accuracy");
            if (acc < 60 && (Integer) d.get("questionCount") > 0) {
                weakestCount++;
                weakness.append(d.get("difficultyLevel")).append("难度题目正确率仅").append(acc)
                        .append("%，").append(d.get("questionCount")).append("题中答对")
                        .append(d.get("correctCount")).append("题；");
            }
        }
        for (Map<String, Object> t : typeDetail) {
            int acc = (Integer) t.get("accuracy");
            if (acc < 60 && (Integer) t.get("questionCount") > 0) {
                weakestCount++;
                weakness.append(t.get("questionType")).append("正确率仅").append(acc)
                        .append("%，").append(t.get("questionCount")).append("题中答对")
                        .append(t.get("correctCount")).append("题；");
            }
        }
        if (weakness.length() > 0) {
            summary.append(" 薄弱环节：").append(weakness.toString());
        }

        // 耗时分析
        if (eu != null && eu.getDurationSeconds() != null && eu.getDurationSeconds() > 0) {
            int secs = eu.getDurationSeconds();
            int minutes = secs / 60;
            summary.append(" 本次考试用时").append(minutes).append("分钟。");
        }

        // ── 5. 学习建议 ──
        List<Map<String, String>> studyTips = new ArrayList<>();

        if (totalAccuracy < 60) {
            studyTips.add(Map.of("title", "基础巩固", "content", "建议重新学习考试涉及的基础知识点，确保对核心概念的理解"));
        }
        if (totalAccuracy < 80) {
            studyTips.add(Map.of("title", "错题复习", "content", "认真分析本次考试的错题，理解每一道题的解题思路"));
        }
        if (totalAccuracy >= 80) {
            studyTips.add(Map.of("title", "能力提升", "content", "基础掌握良好，可尝试更高难度的题目进行能力提升"));
        }

        for (Map<String, Object> d : detail) {
            int acc = (Integer) d.get("accuracy");
            if (acc < 60) {
                String level = (String) d.get("difficultyLevel");
                if ("简单".equals(level)) {
                    studyTips.add(Map.of("title", "简单题训练", "content", "简单题仍有丢分，建议加强基础概念的记忆和理解"));
                } else if ("困难".equals(level)) {
                    studyTips.add(Map.of("title", "难题突破", "content", "困难题目正确率偏低，建议针对性练习并总结解题技巧"));
                } else {
                    studyTips.add(Map.of("title", "中等题提升", "content", "中等难度题目需加强，可通过典型例题加深理解"));
                }
            }
        }
        for (Map<String, Object> t : typeDetail) {
            int acc = (Integer) t.get("accuracy");
            if (acc < 50) {
                String type = (String) t.get("questionType");
                if ("单选题".equals(type)) {
                    studyTips.add(Map.of("title", "单选题技巧", "content", "单选题可通过排除法、对比法等技巧提高正确率"));
                } else if ("多选题".equals(type)) {
                    studyTips.add(Map.of("title", "多选题技巧", "content", "多选题需仔细分析每个选项，注意区分易混淆的答案"));
                } else if ("判断题".equals(type)) {
                    studyTips.add(Map.of("title", "判断题技巧", "content", "判断题要注重关键词的把握，认真审题避免粗心丢分"));
                }
            }
        }
        if (studyTips.isEmpty()) {
            studyTips.add(Map.of("title", "继续加油", "content", "继续保持当前的学习状态，下次考试一定能取得更好成绩！"));
        }

        // ── 6. 组装返回结果 ──
        Map<String, Object> result = new HashMap<>();
        result.put("euId", eu == null ? null : eu.getEuId());
        result.put("score", userScore);
        result.put("status", eu == null ? null : eu.getStatus());
        result.put("totalScore", exam == null ? null : exam.getTotalScore());
        result.put("passScore", passScore);
        result.put("totalQuestions", totalQuestions);
        result.put("totalCorrect", totalCorrect);
        result.put("totalAccuracy", totalAccuracy);
        result.put("passed", passed);
        result.put("durationSeconds", eu == null ? null : eu.getDurationSeconds());
        result.put("detail", detail);
        result.put("typeDetail", typeDetail);
        result.put("summary", summary.toString());
        result.put("studyTips", studyTips);
        return success(result);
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
