package com.exam.exam.service;

import com.exam.exam.domain.dto.CheatRecordDTO;
import java.util.List;

public interface ICheatRecordService {
    List<CheatRecordDTO> selectCheatRecordList(CheatRecordDTO dto);
    CheatRecordDTO selectCheatRecordByEuId(String euId);
    int updateCheatRecord(CheatRecordDTO dto);
    int deleteCheatRecordByEuId(String euId);
    int deleteCheatRecordByEuIds(String[] euIds);
}
