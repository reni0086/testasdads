package com.exam.exam.mapper;

import com.exam.exam.domain.dto.CheatRecordDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface CheatRecordMapper {
    List<CheatRecordDTO> selectCheatRecordList(CheatRecordDTO dto);
    CheatRecordDTO selectCheatRecordByEuId(@Param("euId") String euId);
    int updateCheatRecord(CheatRecordDTO dto);
    int deleteCheatRecordByEuId(@Param("euId") String euId);
    int deleteCheatRecordByEuIds(@Param("euIds") String[] euIds);
}
