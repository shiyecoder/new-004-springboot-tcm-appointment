package com.tcm.controller;

import com.tcm.common.LogOperation;
import com.tcm.common.PageResult;
import com.tcm.common.R;
import com.tcm.common.RequireRole;
import com.tcm.entity.SysNotice;
import com.tcm.service.NoticeService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 站内公告接口。
 */
@RestController
@RequestMapping("/api/notice")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    /** 门户：已发布公告 */
    @GetMapping("/list")
    public R<List<SysNotice>> list() {
        return R.ok(noticeService.published());
    }

    @GetMapping("/page")
    @RequireRole({"manager"})
    public R<PageResult<SysNotice>> page(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int size,
                                         @RequestParam(required = false) Integer status,
                                         @RequestParam(required = false) String targetRole) {
        return R.ok(noticeService.page(page, size, status, targetRole));
    }

    @PostMapping
    @RequireRole({"manager"})
    @LogOperation(module = "公告管理", action = "新建公告")
    public R<Long> save(@RequestBody SysNotice n) {
        return R.ok(noticeService.save(n));
    }

    @PutMapping
    @RequireRole({"manager"})
    @LogOperation(module = "公告管理", action = "编辑公告")
    public R<Void> update(@RequestBody SysNotice n) {
        noticeService.update(n);
        return R.ok();
    }

    @PutMapping("/{id}/status")
    @RequireRole({"manager"})
    @LogOperation(module = "公告管理", action = "发布/下线公告")
    public R<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        noticeService.changeStatus(id, status);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequireRole({"manager"})
    @LogOperation(module = "公告管理", action = "删除公告")
    public R<Void> remove(@PathVariable Long id) {
        noticeService.remove(id);
        return R.ok();
    }
}
