package com.tcm.controller;

import com.tcm.common.LogOperation;
import com.tcm.common.R;
import com.tcm.common.RequireRole;
import com.tcm.entity.Schedule;
import com.tcm.service.ScheduleService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 排班接口：顾客查时段、技师提交排班、馆长批量设置。
 */
@RestController
@RequestMapping("/api/schedule")
public class ScheduleController {

    private final ScheduleService scheduleService;

    public ScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    /** 顾客端：某技师某天的可约时段 */
    @GetMapping("/slots")
    public R<List<Schedule>> slots(@RequestParam Long therapistId,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return R.ok(scheduleService.slots(therapistId, date));
    }

    /** 排班维护：一周视图 */
    @GetMapping("/week")
    @RequireRole({"manager", "reception", "therapist"})
    public R<Map<String, Object>> week(@RequestParam Long therapistId,
                                       @RequestParam(required = false)
                                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate) {
        return R.ok(scheduleService.week(therapistId, startDate));
    }

    /** 按周批量设置可约时段 */
    @PostMapping("/batch")
    @RequireRole({"manager", "therapist"})
    @LogOperation(module = "排班维护", action = "批量设置时段")
    public R<Map<String, Object>> batch(@RequestBody Map<String, Object> body) {
        Long therapistId = body.get("therapistId") == null ? null
                : Long.valueOf(String.valueOf(body.get("therapistId")));
        LocalDate start = body.get("startDate") == null ? LocalDate.now()
                : LocalDate.parse(String.valueOf(body.get("startDate")));
        int days = body.get("days") == null ? 7 : Integer.parseInt(String.valueOf(body.get("days")));
        @SuppressWarnings("unchecked")
        List<String> slots = (List<String>) body.get("slots");
        int created = scheduleService.batch(therapistId, start, days, slots);
        return R.ok(Map.of("created", created, "message", "已生成 " + created + " 个可约时段"));
    }

    /** 临时停用 / 恢复 */
    @PutMapping("/{id}/status")
    @RequireRole({"manager", "therapist"})
    @LogOperation(module = "排班维护", action = "调整时段状态")
    public R<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        scheduleService.changeStatus(id, status);
        return R.ok();
    }
}
