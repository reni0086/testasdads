package com.exam.exam.controller;

import java.util.List;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.exam.system.general.core.controller.BaseController;
import com.exam.system.general.core.domain.AjaxResult;
import com.exam.exam.domain.dto.CheatRecordDTO;
import com.exam.exam.service.ICheatRecordService;
import com.exam.system.general.utils.poi.ExcelUtil;
import com.exam.system.general.core.page.TableDataInfo;

@RestController
@RequestMapping("/exam/cheatRecord")
public class CheatRecordController extends BaseController {
    @Autowired
    private ICheatRecordService cheatRecordService;

    /**
     * 查询作弊记录列表
     */
    @GetMapping("/list")
    public TableDataInfo list(CheatRecordDTO dto) {
        startPage();
        List<CheatRecordDTO> list = cheatRecordService.selectCheatRecordList(dto);
        return getDataTable(list);
    }

    /**
     * 导出作弊记录列表
     */
    @PostMapping("/export")
    public void export(HttpServletResponse response, CheatRecordDTO dto) {
        List<CheatRecordDTO> list = cheatRecordService.selectCheatRecordList(dto);
        ExcelUtil<CheatRecordDTO> util = new ExcelUtil<CheatRecordDTO>(CheatRecordDTO.class);
        util.exportExcel(response, list, "作弊记录数据");
    }

    /**
     * 获取作弊记录详细信息
     */
    @GetMapping(value = "/{euId}")
    public AjaxResult getInfo(@PathVariable("euId") String euId) {
        return success(cheatRecordService.selectCheatRecordByEuId(euId));
    }

    /**
     * 修改作弊记录（审核/标记）
     */
    @PutMapping
    public AjaxResult edit(@RequestBody CheatRecordDTO dto) {
        return toAjax(cheatRecordService.updateCheatRecord(dto));
    }

    /**
     * 删除作弊记录
     */
    @DeleteMapping("/{euIds}")
    public AjaxResult remove(@PathVariable String[] euIds) {
        return toAjax(cheatRecordService.deleteCheatRecordByEuIds(euIds));
    }
}
