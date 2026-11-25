package com.tcm.controller;

import com.tcm.common.LogOperation;
import com.tcm.common.PageResult;
import com.tcm.common.R;
import com.tcm.common.RequireRole;
import com.tcm.entity.Therapist;
import com.tcm.service.TherapistService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 技师档案接口。可约技师对顾客开放，档案维护仅馆长。
 */
@RestController
@RequestMapping("/api/therapist")
public class TherapistController {

    private final TherapistService therapistService;

    public TherapistController(TherapistService therapistService) {
        this.therapistService = therapistService;
    }

    /** 顾客端：可约技师（按项目过滤） */
    @GetMapping("/available")
    public R<List<Map<String, Object>>> available(@RequestParam(required = false) Long itemId) {
        return R.ok(therapistService.available(itemId));
    }

    @GetMapping("/page")
    @RequireRole({"manager", "reception"})
    public R<PageResult<Therapist>> page(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int size,
                                         @RequestParam(required = false) Integer status,
                                         @RequestParam(required = false) String keyword) {
        return R.ok(therapistService.page(page, size, status, keyword));
    }

    /** 下拉选项：排班、代客预约都要用 */
    @GetMapping("/options")
    public R<List<Map<String, Object>>> options() {
        return R.ok(therapistService.options());
    }

    @GetMapping("/{id}")
    public R<Therapist> detail(@PathVariable Long id) {
        return R.ok(therapistService.detail(id));
    }

    @PostMapping
    @RequireRole({"manager"})
    @LogOperation(module = "技师管理", action = "录入技师")
    public R<Long> save(@RequestBody Therapist t) {
        return R.ok(therapistService.save(t));
    }

    @PutMapping
    @RequireRole({"manager"})
    @LogOperation(module = "技师管理", action = "编辑技师")
    public R<Void> update(@RequestBody Therapist t) {
        therapistService.update(t);
        return R.ok();
    }

    @PutMapping("/{id}/leave")
    @RequireRole({"manager"})
    @LogOperation(module = "技师管理", action = "办理离职")
    public R<Void> leave(@PathVariable Long id) {
        therapistService.leave(id);
        return R.ok();
    }
}
