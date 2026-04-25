package com.exam.exam.service.impl;

import com.exam.exam.domain.dto.CheatRecordDTO;
import com.exam.exam.mapper.CheatRecordMapper;
import com.exam.exam.service.ICheatRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CheatRecordServiceImpl implements ICheatRecordService {
    @Autowired
    private CheatRecordMapper cheatRecordMapper;

    @Override
    public List<CheatRecordDTO> selectCheatRecordList(CheatRecordDTO dto) {
        return cheatRecordMapper.selectCheatRecordList(dto);
    }

    @Override
    public CheatRecordDTO selectCheatRecordByEuId(String euId) {
        return cheatRecordMapper.selectCheatRecordByEuId(euId);
    }

    @Override
    public int updateCheatRecord(CheatRecordDTO dto) {
        return cheatRecordMapper.updateCheatRecord(dto);
    }

    @Override
    public int deleteCheatRecordByEuId(String euId) {
        return cheatRecordMapper.deleteCheatRecordByEuId(euId);
    }

    @Override
    public int deleteCheatRecordByEuIds(String[] euIds) {
        return cheatRecordMapper.deleteCheatRecordByEuIds(euIds);
    }
}
