package com.exam.exam.mapper;

import com.exam.exam.domain.ExamBehaviorLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ExamBehaviorLogMapper {
    int insertExamBehaviorLog(ExamBehaviorLog log);
}
