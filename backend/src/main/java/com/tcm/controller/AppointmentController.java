package com.tcm.controller;

import com.tcm.common.LogOperation;
import com.tcm.common.PageResult;
import com.tcm.common.R;
import com.tcm.common.RequireRole;
import com.tcm.entity.Appointment;
import com.tcm.service.AppointmentService;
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
 * 预约单接口（需求文档 5.3）。
 */
@RestController
@RequestMapping("/api/appointment")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @GetMapping("/page")
    @RequireRole({"manager", "reception", "therapist"})
    public R<PageResult<Appointment>> page(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size,
                                           @RequestParam(required = false) Integer status,
                                           @RequestParam(required = false)
                                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                           @RequestParam(required = false) Long therapistId,
                                           @RequestParam(required = false) String keyword) {
        return R.ok(appointmentService.page(page, size, status, date, therapistId, keyword));
    }

    /** 顾客端：我的预约 */
    @GetMapping("/my")
    public R<List<Appointment>> my(@RequestParam(required = false) Integer status) {
        return R.ok(appointmentService.my(status));
    }

    /** 前台/馆长：代客预约时选顾客 */
    @GetMapping("/customer-options")
    @RequireRole({"manager", "reception"})
    public R<List<Map<String, Object>>> customerOptions(@RequestParam(required = false) String keyword) {
        return R.ok(appointmentService.customerOptions(keyword));
    }

    @GetMapping("/{id}")
    public R<Appointment> detail(@PathVariable Long id) {
        return R.ok(appointmentService.detail(id));
    }

    /** 创建预约：顾客自助下单或前台代客预约 */
    @PostMapping
    @RequireRole({"manager", "reception", "customer"})
    @LogOperation(module = "预约管理", action = "创建预约")
    public R<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        return R.ok(appointmentService.create(body));
    }

    @PutMapping("/{id}/cancel")
    @LogOperation(module = "预约管理", action = "取消预约")
    public R<Map<String, Object>> cancel(@PathVariable Long id,
                                         @RequestBody(required = false) Map<String, Object> body) {
        String reason = body == null ? null : String.valueOf(body.getOrDefault("reason", ""));
        return R.ok(appointmentService.cancel(id, reason));
    }

    @PutMapping("/{id}/reschedule")
    @RequireRole({"manager", "reception", "customer"})
    @LogOperation(module = "预约管理", action = "改约")
    public R<Void> reschedule(@PathVariable Long id,
                              @RequestBody Map<String, Object> body) {
        Long scheduleId = Long.valueOf(String.valueOf(body.get("scheduleId")));
        appointmentService.reschedule(id, scheduleId);
        return R.ok();
    }

    @PutMapping("/{id}/absent")
    @RequireRole({"manager", "reception"})
    @LogOperation(module = "预约管理", action = "标记爽约")
    public R<Void> absent(@PathVariable Long id) {
        appointmentService.markAbsent(id);
        return R.ok();
    }
}
