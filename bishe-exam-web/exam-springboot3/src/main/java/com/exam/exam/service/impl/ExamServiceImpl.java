package com.exam.exam.service.impl;

import java.util.*;
import java.util.stream.Collectors;

import com.exam.exam.domain.Eq;
import com.exam.exam.domain.Questions;
import com.exam.exam.service.IEqService;
import com.exam.exam.service.IQuestionsService;
import com.exam.system.general.utils.DateUtils;
import com.exam.system.general.utils.uuid.IdUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.exam.exam.mapper.ExamMapper;
import com.exam.exam.domain.Exam;
import com.exam.exam.service.IExamService;
import org.apache.ibatis.session.ExecutorType;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.util.CollectionUtils;

/**
 * 考试Service业务层处理
 *
 * @author huacai
 * @date 2025-09-27
 */
@Service
public class ExamServiceImpl implements IExamService {
    @Autowired
    private ExamMapper examMapper;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Autowired
    private IEqService eqService;

    @Autowired
    private IQuestionsService questionsService;

    /**
     * 查询考试
     *
     * @param examId 考试主键
     * @return 考试
     */
    @Override
    public Exam selectExamByExamId(String examId) {
        return examMapper.selectExamByExamId(examId);
    }

    /**
     * 查询考试列表
     *
     * @param exam 考试
     * @return 考试
     */
    @Override
    public List<Exam> selectExamList(Exam exam) {
        return examMapper.selectExamList(exam);
    }

    /**
     * 新增考试
     *
     * @param exam 考试
     * @return 结果
     */
    @Override
    public int insertExam(Exam exam) {
        exam.setCreateTime(DateUtils.getNowDate());
        exam.setExamId(IdUtils.fastSimpleUUID());
        return examMapper.insertExam(exam);
    }

    /**
     * 批量新增考试
     *
     * @param exams 考试List
     * @return 结果
     */
    @Override
    public int batchInsertExam(List<Exam> exams) {
        SqlSession sqlSession = sqlSessionFactory.openSession(ExecutorType.BATCH, false);
        int count = 0;
        if (!CollectionUtils.isEmpty(exams)) {
            try {
                for (int i = 0; i < exams.size(); i++) {
                    int row = examMapper.insertExam(exams.get(i));
                    // 防止内存溢出，每100次提交一次,并清除缓存
                    boolean bool = (i > 0 && i % 100 == 0) || i == exams.size() - 1;
                    if (bool) {
                        sqlSession.commit();
                        sqlSession.clearCache();
                    }
                    count = i + 1;
                }
            } catch (Exception e) {
                e.printStackTrace();
                // 没有提交的数据可以回滚
                sqlSession.rollback();
            } finally {
                sqlSession.close();
                return count;
            }
        }
        return count;
    }

    /**
     * 修改考试
     *
     * @param exam 考试
     * @return 结果
     */
    @Override
    public int updateExam(Exam exam) {
        return examMapper.updateExam(exam);
    }

    /**
     * 批量删除考试
     *
     * @param examIds 需要删除的考试主键
     * @return 结果
     */
    @Override
    public int deleteExamByExamIds(String[] examIds) {
        return examMapper.deleteExamByExamIds(examIds);
    }

    /**
     * 删除考试信息
     *
     * @param examId 考试主键
     * @return 结果
     */
    @Override
    public int deleteExamByExamId(String examId) {
        return examMapper.deleteExamByExamId(examId);
    }

    /**
     * 自动组卷
     *
     * @param examId 考试ID
     * @return 返回实际生成的试卷总分
     */
    @Override
    public int autoCompose(String examId) {
        Exam exam = examMapper.selectExamByExamId(examId);
        if (exam == null) {
            throw new RuntimeException("考试信息不存在, 请检查考试ID是否正确");
        }

        if (exam.getTotalScore() == null || exam.getTotalScore() <= 0) {
            throw new RuntimeException("考试总分必须大于0, 请设置合理的总分值");
        }

        if (exam.getCategoryId() == null || exam.getCategoryId().isEmpty()) {
            throw new RuntimeException("考试分类不能为空, 请指定考试所属的分类");
        }

        eqService.deleteEqByExamId(examId);

        Questions questionParam = new Questions();
        questionParam.setCategoryId(exam.getCategoryId());
        List<Questions> allQuestions = questionsService.selectQuestionsList(questionParam);

        if (allQuestions.isEmpty()) {
            throw new RuntimeException("该分类下没有题目, 请先添加题目到题库");
        }

        allQuestions.forEach(q -> {
            if (q.getDifficultyLevel() == null || q.getDifficultyLevel().isEmpty()) {
                q.setDifficultyLevel("中等");
            }
        });

        Map<String, List<Questions>> questionsByType = allQuestions.stream()
                .collect(Collectors.groupingBy(Questions::getType));

        if (!questionsByType.containsKey("单选题")
                || !questionsByType.containsKey("多选题")
                || !questionsByType.containsKey("判断题")) {
            throw new RuntimeException("该分类下缺少必要的题型, 请确保题库中包含单选题和多选题以及判断题");
        }

        Set<String> difficultySet = allQuestions.stream()
                .map(Questions::getDifficultyLevel)
                .collect(Collectors.toSet());
        if (!difficultySet.contains("简单") || !difficultySet.contains("中等") || !difficultySet.contains("困难")) {
            throw new RuntimeException("组卷失败: 当前分类下题目难度必须包含简单/中等/困难");
        }

        Long totalScore = exam.getTotalScore();
        List<Eq> examQuestions;

        String paperDifficulty = exam.getPaperDifficulty();
        if (paperDifficulty != null && !paperDifficulty.isEmpty()) {
            examQuestions = allocateQuestionsByDifficulty(questionsByType, examId, totalScore, allQuestions, paperDifficulty);
        } else {
            examQuestions = allocateQuestions(questionsByType, examId, totalScore, allQuestions);
        }

        if (examQuestions.isEmpty()) {
            throw new RuntimeException("无法根据现有题目生成符合要求的试卷, 可能是因为题目数量不足");
        }

        for (Eq eq : examQuestions) {
            eqService.insertEq(eq);
        }

        return (int) examQuestions.stream().mapToLong(Eq::getScore).sum();
    }

    /**
     * 根据难度策略分配题目
     * @param questionsByType 按题型分类的题目
     * @param examId 考试ID
     * @param totalScore 总分
     * @param allQuestions 所有题目列表
     * @param paperDifficulty 试卷难度: simple=简单卷 medium=中等卷 hard=困难卷
     * @return 分配好的题目列表
     */
    private List<Eq> allocateQuestionsByDifficulty(Map<String, List<Questions>> questionsByType,
                                                    String examId, long totalScore,
                                                    List<Questions> allQuestions,
                                                    String paperDifficulty) {
        List<Eq> result = new ArrayList<>();

        // 三种难度对应的题目难度值
        String simple = "简单";
        String medium = "中等";
        String hard = "困难";

        // 简单卷: 6简单 3中等 1困难 (简单占60%)
        // 中等卷: 3简单 5中等 2困难 (中等占50%)
        // 困难卷: 1简单 3中等 6困难 (困难占60%)
        Map<String, Map<String, Double>> difficultyRatios;
        if ("simple".equals(paperDifficulty)) {
            difficultyRatios = Map.of(
                simple,  Map.of(simple, 0.60, medium, 0.30, hard, 0.10),
                medium,  Map.of(simple, 0.30, medium, 0.50, hard, 0.20),
                hard,    Map.of(simple, 0.10, medium, 0.30, hard, 0.60)
            );
        } else if ("hard".equals(paperDifficulty)) {
            difficultyRatios = Map.of(
                simple,  Map.of(simple, 0.10, medium, 0.30, hard, 0.60),
                medium,  Map.of(simple, 0.20, medium, 0.50, hard, 0.30),
                hard,    Map.of(simple, 0.60, medium, 0.30, hard, 0.10)
            );
        } else {
            // medium (default 中等卷)
            difficultyRatios = Map.of(
                simple,  Map.of(simple, 0.30, medium, 0.50, hard, 0.20),
                medium,  Map.of(simple, 0.30, medium, 0.50, hard, 0.20),
                hard,    Map.of(simple, 0.30, medium, 0.50, hard, 0.20)
            );
        }

        Map<String, Double> ratioMap = difficultyRatios.get(paperDifficulty);
        double simpleRatio = ratioMap.get(simple);
        double mediumRatio = ratioMap.get(medium);
        double hardRatio = ratioMap.get(hard);

        // 按难度分组题目
        Map<String, List<Questions>> questionsByDifficulty = allQuestions.stream()
                .collect(Collectors.groupingBy(Questions::getDifficultyLevel));
        List<Questions> simpleQuestions = questionsByDifficulty.getOrDefault(simple, new ArrayList<>());
        List<Questions> mediumQuestions = questionsByDifficulty.getOrDefault(medium, new ArrayList<>());
        List<Questions> hardQuestions = questionsByDifficulty.getOrDefault(hard, new ArrayList<>());

        // 计算各难度分配的分数
        long simpleScore = (long) Math.floor(totalScore * simpleRatio);
        long mediumScore = (long) Math.floor(totalScore * mediumRatio);
        long hardScore = totalScore - simpleScore - mediumScore;

        // 每种难度至少一道题(5分)
        if (simpleScore < 5) simpleScore = 5;
        if (mediumScore < 5) mediumScore = 5;
        if (hardScore < 5) hardScore = 5;

        // 保证总分不超过限制, 优先从中等难度扣除
        long adjustedTotal = simpleScore + mediumScore + hardScore;
        if (adjustedTotal > totalScore) {
            long diff = adjustedTotal - totalScore;
            if (mediumScore - diff >= 5) {
                mediumScore -= diff;
            } else {
                mediumScore = 5;
                diff = adjustedTotal - totalScore - (mediumScore - 5);
                if (simpleScore - diff >= 5) {
                    simpleScore -= diff;
                } else {
                    simpleScore = 5;
                    hardScore -= (diff - (simpleScore - 5));
                }
            }
        }

        // 题型优先级
        List<String> questionTypes = Arrays.asList("单选题", "多选题", "判断题");
        HashMap<String, Integer> minScoreMap = new HashMap<>();
        minScoreMap.put("单选题", 5);
        minScoreMap.put("判断题", 5);
        minScoreMap.put("多选题", 10);

        // 为每种难度分配题目
        // 策略: 先每种题型各选一道(保证题型覆盖), 然后按难度分数比例继续选
        Map<String, List<Questions>> poolByTypeAndDiff = allQuestions.stream()
                .collect(Collectors.groupingBy(Questions::getDifficultyLevel,
                        Collectors.groupingBy(Questions::getType)))
                .getOrDefault(simple, new HashMap<>());

        // 收集所有难度下每种题型的题目
        Map<String, Map<String, List<Questions>>> diffTypeMap = new HashMap<>();
        diffTypeMap.put(simple, new HashMap<>());
        diffTypeMap.put(medium, new HashMap<>());
        diffTypeMap.put(hard, new HashMap<>());
        for (Questions q : allQuestions) {
            String diff = q.getDifficultyLevel();
            String type = q.getType();
            diffTypeMap.computeIfAbsent(diff, k -> new HashMap<>())
                    .computeIfAbsent(type, k -> new ArrayList<>()).add(q);
        }

        // 按难度分配题目
        allocateByDifficulty(result, examId, diffTypeMap.get(simple), questionTypes, minScoreMap,
                simpleScore, allQuestions);
        allocateByDifficulty(result, examId, diffTypeMap.get(medium), questionTypes, minScoreMap,
                mediumScore, allQuestions);
        allocateByDifficulty(result, examId, diffTypeMap.get(hard), questionTypes, minScoreMap,
                hardScore, allQuestions);

        return result;
    }

    private void allocateByDifficulty(List<Eq> result, String examId,
                                     Map<String, List<Questions>> typeQuestions,
                                     List<String> questionTypes,
                                     Map<String, Integer> minScoreMap,
                                     long targetScore,
                                     List<Questions> allQuestions) {
        if (targetScore <= 0) return;

        Set<String> selectedIds = result.stream().map(Eq::getQuestionId).collect(Collectors.toSet());

        // 先每种题型各选一道
        for (String type : questionTypes) {
            List<Questions> pool = typeQuestions.getOrDefault(type, new ArrayList<>());
            pool = pool.stream()
                    .filter(q -> !selectedIds.contains(q.getQuestionId()))
                    .collect(Collectors.toList());
            if (!pool.isEmpty()) {
                Collections.shuffle(pool);
                Questions q = pool.get(0);
                Eq eq = new Eq();
                eq.setEqId(IdUtils.fastSimpleUUID());
                eq.setExamId(examId);
                eq.setQuestionId(q.getQuestionId());
                eq.setScore(Long.valueOf(minScoreMap.getOrDefault(type, 5)));
                eq.setCreateTime(new Date());
                result.add(eq);
                selectedIds.add(q.getQuestionId());
            }
        }

        // 计算已分配的分数
        long allocated = result.stream()
                .filter(eq -> {
                    Questions q = allQuestions.stream()
                            .filter(qq -> qq.getQuestionId().equals(eq.getQuestionId()))
                            .findFirst().orElse(null);
                    return q != null && typeQuestions.containsKey(q.getType());
                })
                .mapToLong(Eq::getScore).sum();

        long remaining = targetScore - allocated;
        if (remaining <= 0) return;

        // 按题型优先级继续分配
        while (remaining > 0) {
            boolean added = false;
            for (String type : questionTypes) {
                if (remaining <= 0) break;
                List<Questions> pool = typeQuestions.getOrDefault(type, new ArrayList<>());
                pool = pool.stream()
                        .filter(q -> !selectedIds.contains(q.getQuestionId()))
                        .collect(Collectors.toList());
                if (pool.isEmpty()) continue;
                Collections.shuffle(pool);
                Questions q = pool.get(0);
                int minScore = minScoreMap.getOrDefault(type, 5);
                long allocateScore = Math.min(remaining, minScore);
                Eq eq = new Eq();
                eq.setEqId(IdUtils.fastSimpleUUID());
                eq.setExamId(examId);
                eq.setQuestionId(q.getQuestionId());
                eq.setScore(allocateScore);
                eq.setCreateTime(new Date());
                result.add(eq);
                selectedIds.add(q.getQuestionId());
                remaining -= allocateScore;
                added = true;
                break;
            }
            if (!added) break;
        }

        // 剩余分数追加到多选题上
        if (remaining > 0) {
            for (String type : Arrays.asList("多选题", "单选题", "判断题")) {
                final long finalRemaining = remaining;
                Optional<Eq> target = result.stream()
                        .filter(eq -> {
                            Questions q = allQuestions.stream()
                                    .filter(qq -> qq.getQuestionId().equals(eq.getQuestionId()))
                                    .findFirst().orElse(null);
                            return q != null && type.equals(q.getType())
                                    && typeQuestions.containsKey(q.getType());
                        })
                        .findFirst();
                if (target.isPresent()) {
                    target.get().setScore(target.get().getScore() + finalRemaining);
                    break;
                }
            }
        }
    }

    /**
     * 根据策略分配题目 (原有逻辑, 兼容未设置难度的考试)
     * @param questionsByType 按题型分类的题目
     * @param examId 考试ID
     * @param totalScore 总分
     * @param allQuestions 所有题目列表
     * @return 分配好的题目列表
     */
    private List<Eq> allocateQuestions(Map<String, List<Questions>> questionsByType,
                                       String examId, long totalScore, List<Questions> allQuestions) {
        //准备一个空列表来存放最终选中的题目
        List<Eq> result = new ArrayList<>();

        //定义每种题型的最低分值要求
        // - 单选题至少5分一道
        // - 判断题至少5分一道
        // - 多选题至少10分一道
        HashMap<String, Integer> minScoreMap = new HashMap<>();
        minScoreMap.put("单选题", 5);
        minScoreMap.put("判断题", 5);
        minScoreMap.put("多选题", 10);

        //定义题型优先级顺序
        //先考虑单选题, 然后多选题, 最后判断题
        List<String> questionTypes = Arrays.asList("单选题", "多选题", "判断题");

        //先为每种题型分配一道题, 确保试卷包含所有题型
        long currentScore = 0; //当前已分配的分数
        HashMap<String, Questions> selectedQuestions = new HashMap<>(); //临时存放选中的题目

        //为每种题型选择第一道题目
        for (String type : questionTypes) {
            List<Questions> questions = questionsByType.get(type);
            System.out.println(questions);
            //随机打乱题目顺序, 这样每次组卷都会得到不同的题目
            Collections.shuffle(questions);

            //选择第一道题目
            Questions question = questions.get(0);
            selectedQuestions.put(type, question);

            //加上这道题的最低分数
            int minScore = minScoreMap.get(type);
            currentScore += minScore;
        }

        //创建初始题目并且添加到结果列表中
        for (String type : questionTypes) {
            Questions question = selectedQuestions.get(type);
            System.out.println(question);
            Eq eq = new Eq();
            eq.setEqId(IdUtils.fastSimpleUUID());
            eq.setExamId(examId);
            eq.setQuestionId(question.getQuestionId());
            eq.setScore(Long.valueOf(minScoreMap.get(type)));
            eq.setCreateTime(new Date());
            result.add(eq);
        }

        //计算分配完基础题目后的剩余分数
        long remainingScore = totalScore - currentScore;

        //如果还有剩余分数, 继续分配题目直到分数用完或者题目不够
        while (remainingScore > 0) {
            //标记本轮是否成功添加了题目
            boolean added = false;
            //按优先级顺序为每种题型分配题目
            for (String type : questionTypes) {
                //如果剩余分数已经用完, 就停止添加
                if (remainingScore <= 0) {
                    break;
                }

                //获取该题型的所有题目, 并排除已经选中的题目
                List<Questions> questionsOfType = questionsByType.get(type);
                List<Questions> availableQuestions = questionsOfType.stream()
                        .filter(q -> result.stream().noneMatch(eq -> eq.getQuestionId().equals(q.getQuestionId())))
                        .collect(Collectors.toList());

                //如果该题型没有可选题目了, 就尝试下一种题型
                if (availableQuestions.isEmpty()) {
                    continue;
                }

                //随机选取一道题目
                Collections.shuffle(availableQuestions);
                Questions question = availableQuestions.get(0);

                //分配分数: 最多分配剩余分数, 但是至少分配该题型最低分
                Integer minScore = minScoreMap.get(type);
                long allocateScore = Math.min(remainingScore, minScore);

                //创建题目关联对象
                Eq eq = new Eq();
                eq.setEqId(IdUtils.fastSimpleUUID());
                eq.setExamId(examId);
                eq.setQuestionId(question.getQuestionId());
                eq.setScore(allocateScore);
                eq.setCreateTime(new Date());
                result.add(eq);

                //更新剩余分数
                remainingScore -= allocateScore;
                //标记本轮成功添加了题目
                added = true;
                //添加一道题后就跳出循环, 重新开始下一轮
                break;
            }

            //如果一轮下来没有添加任何题目 (可能所有题型的题目都用完了)
            //就跳出循环, 避免无限循环
            if (!added) {
                break;
            }
        }

        //如果还有分数没分配完, 就处理剩余分数
        if (remainingScore > 0) {
            //定义分数调整的优先级顺序: 先调整多选题 然后单选题 最后判断题
            List<String> adjustOrder = Arrays.asList("多选题", "单选题", "判断题");
            for (String type : adjustOrder) {
                //如果剩余分数已经分配完, 就停止调整
                if (remainingScore <= 0) break;

                //找到该类型的第一个题目进行分数调整
                Optional<Eq> eqOptional = result.stream()
                        .filter(eq -> {
                            //通过题目ID找到对应的题目对象
                            String questionId = eq.getQuestionId();
                            Questions q = allQuestions.stream()
                                    .filter(question -> question.getQuestionId().equals(questionId))
                                    .findFirst().orElse(null);
                            //检查题目类型是否匹配
                            return q != null && q.getType().equals(type);
                        })
                        .findFirst();

                //如果找到该类型的题目, 就把剩余分数添加到这个题目上
                if (eqOptional.isPresent()) {
                    Eq eq = eqOptional.get();
                    eq.setScore(eq.getScore() + remainingScore);
                    //剩余分数全部分配
                    remainingScore = 0;
                }
            }
        }

        //确保简单/中等/困难都至少出现一次
        Set<String> selectedDiff = result.stream()
                .map(eq -> allQuestions.stream()
                        .filter(q -> q.getQuestionId().equals(eq.getQuestionId()))
                        .findFirst()
                        .map(Questions::getDifficultyLevel)
                        .orElse("中等"))
                .collect(Collectors.toSet());
        List<String> requiredDiff = Arrays.asList("简单", "中等", "困难");
        for (String diff : requiredDiff) {
            if (selectedDiff.contains(diff)) {
                continue;
            }
            Optional<Questions> candidate = allQuestions.stream()
                    .filter(q -> diff.equals(q.getDifficultyLevel()))
                    .filter(q -> result.stream().noneMatch(eq -> eq.getQuestionId().equals(q.getQuestionId())))
                    .findFirst();
            if (candidate.isPresent()) {
                Eq extra = new Eq();
                extra.setEqId(IdUtils.fastSimpleUUID());
                extra.setExamId(examId);
                extra.setQuestionId(candidate.get().getQuestionId());
                extra.setScore(5L);
                extra.setCreateTime(new Date());
                result.add(extra);
            }
        }

        //返回最终的题目分配列表结果
        return result;
    }

}
