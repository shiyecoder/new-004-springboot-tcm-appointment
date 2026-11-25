package com.tcm.controller;

import com.tcm.common.R;
import com.tcm.common.RequireRole;
import com.tcm.service.StatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 经营统计接口：看板、上座率、项目销量、到期提醒。
 */
@RestController
@RequestMapping("/api/stat")
public class StatController {

    private final StatService statService;

    public StatController(StatService statService) {
        this.statService = statService;
    }

    /** 看板：KPI + 近 7 日趋势 + 分类占比 + 上座率 + 待办 */
    @GetMapping("/dashboard")
    @RequireRole({"manager", "reception"})
    public R<Map<String, Object>> dashboard() {
        return R.ok(statService.dashboard());
    }

    /** 顾客端首页概览（在岗技师数、在售项目数、平均评分） */
    @GetMapping("/summary")
    public R<Map<String, Object>> summary() {
        return R.ok(statService.publicSummary());
    }

    @GetMapping("/occupancy")
    @RequireRole({"manager", "reception"})
    public R<List<Map<String, Object>>> occupancy(@RequestParam(required = false) Long therapistId) {
        return R.ok(statService.occupancy(therapistId));
    }

    @GetMapping("/item-sales")
    @RequireRole({"manager", "reception"})
    public R<List<Map<String, Object>>> itemSales() {
        return R.ok(statService.itemSales());
    }

    @GetMapping("/expiring")
    @RequireRole({"manager", "reception"})
    public R<List<Map<String, Object>>> expiring(@RequestParam(defaultValue = "30") int days) {
        return R.ok(statService.expiring(days));
    }
}
