package com.tcm.controller;

import com.tcm.common.LogOperation;
import com.tcm.common.PageResult;
import com.tcm.common.R;
import com.tcm.common.RequireRole;
import com.tcm.entity.ServiceRecord;
import com.tcm.service.RecordService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 服务记录与评价接口。
 */
@RestController
@RequestMapping("/api/record")
public class RecordController {

    private final RecordService recordService;

    public RecordController(RecordService recordService) {
        this.recordService = recordService;
    }

    @GetMapping("/page")
    @RequireRole({"manager", "reception", "therapist"})
    public R<PageResult<ServiceRecord>> page(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "10") int size,
                                             @RequestParam(required = false) Long therapistId,
                                             @RequestParam(required = false) Integer star,
                                             @RequestParam(required = false)
                                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return R.ok(recordService.page(page, size, therapistId, star, date));
    }

    /** 顾客端：我的服务记录（未评价的可补评） */
    @GetMapping("/my")
    public R<List<ServiceRecord>> my() {
        return R.ok(recordService.my());
    }

    /** 评价服务：评分计入技师星级 */
    @PostMapping("/comment")
    @LogOperation(module = "服务记录", action = "评价服务")
    public R<Map<String, Object>> comment(@RequestBody Map<String, Object> body) {
        Long recordId = Long.valueOf(String.valueOf(body.get("recordId")));
        Integer star = Integer.valueOf(String.valueOf(body.get("star")));
        String comment = body.get("comment") == null ? null : String.valueOf(body.get("comment"));
        return R.ok(recordService.comment(recordId, star, comment));
    }
}
