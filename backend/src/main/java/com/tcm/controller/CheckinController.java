package com.tcm.controller;

import com.tcm.common.LogOperation;
import com.tcm.common.R;
import com.tcm.common.RequireRole;
import com.tcm.service.AppointmentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 到店核销接口（需求文档 5.3 的 /api/checkin）。
 * 核销是写操作，要求幂等：重复提交返回 409。
 */
@RestController
@RequestMapping("/api/checkin")
public class CheckinController {

    private final AppointmentService appointmentService;

    public CheckinController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    /** 核销前预览：展示卡余额与本次扣次，不产生任何写入 */
    @GetMapping("/preview")
    @RequireRole({"manager", "reception"})
    public R<Map<String, Object>> preview(@RequestParam String appointNo) {
        return R.ok(appointmentService.preview(appointNo.trim()));
    }

    /** 扫码核销：扣次 + 生成服务记录 */
    @PostMapping
    @RequireRole({"manager", "reception"})
    @LogOperation(module = "到店核销", action = "核销预约")
    public R<Map<String, Object>> checkin(@RequestBody Map<String, Object> body) {
        String appointNo = body.get("appointNo") == null ? "" : String.valueOf(body.get("appointNo")).trim();
        String content = body.get("content") == null ? null : String.valueOf(body.get("content"));
        return R.ok(appointmentService.checkin(appointNo, content));
    }
}
