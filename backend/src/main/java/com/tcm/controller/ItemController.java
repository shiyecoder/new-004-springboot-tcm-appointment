package com.tcm.controller;

import com.tcm.common.LogOperation;
import com.tcm.common.PageResult;
import com.tcm.common.R;
import com.tcm.common.RequireRole;
import com.tcm.entity.TherapyItem;
import com.tcm.service.ItemService;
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
 * 理疗项目接口。列表与详情对顾客开放，增删改仅馆长。
 */
@RestController
@RequestMapping("/api/item")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    /** 顾客端项目列表（只含上架） */
    @GetMapping("/list")
    public R<List<TherapyItem>> list(@RequestParam(required = false) String category,
                                     @RequestParam(required = false) String keyword,
                                     @RequestParam(required = false) String indication) {
        return R.ok(itemService.list(category, keyword, indication));
    }

    /** 后台分页列表（含下架） */
    @GetMapping("/page")
    @RequireRole({"manager", "reception"})
    public R<PageResult<TherapyItem>> page(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size,
                                           @RequestParam(required = false) String category,
                                           @RequestParam(required = false) Integer status,
                                           @RequestParam(required = false) String keyword) {
        return R.ok(itemService.page(page, size, category, status, keyword));
    }

    @GetMapping("/{id}")
    public R<TherapyItem> detail(@PathVariable Long id) {
        return R.ok(itemService.detail(id));
    }

    @PostMapping
    @RequireRole({"manager"})
    @LogOperation(module = "项目管理", action = "新增项目")
    public R<Long> save(@RequestBody TherapyItem item) {
        return R.ok(itemService.save(item));
    }

    @PutMapping
    @RequireRole({"manager"})
    @LogOperation(module = "项目管理", action = "编辑项目")
    public R<Void> update(@RequestBody TherapyItem item) {
        itemService.update(item);
        return R.ok();
    }

    @PutMapping("/{id}/status")
    @RequireRole({"manager"})
    @LogOperation(module = "项目管理", action = "上下架项目")
    public R<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        itemService.changeStatus(id, status);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequireRole({"manager"})
    @LogOperation(module = "项目管理", action = "删除项目")
    public R<Void> remove(@PathVariable Long id) {
        itemService.remove(id);
        return R.ok();
    }
}
