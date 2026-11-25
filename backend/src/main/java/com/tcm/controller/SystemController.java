package com.tcm.controller;

import com.tcm.common.LogOperation;
import com.tcm.common.PageResult;
import com.tcm.common.R;
import com.tcm.common.RequireRole;
import com.tcm.entity.SysMenu;
import com.tcm.entity.SysOperationLog;
import com.tcm.entity.SysRole;
import com.tcm.entity.SysUser;
import com.tcm.service.SystemService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * 系统管理：用户、角色与菜单分配、菜单维护、操作日志。全部仅馆长可访问。
 */
@RestController
@RequestMapping("/api/sys")
@RequireRole({"manager"})
public class SystemController {

    private final SystemService systemService;

    public SystemController(SystemService systemService) {
        this.systemService = systemService;
    }

    // ---------------- 用户 ----------------

    @GetMapping("/user/page")
    public R<PageResult<SysUser>> userPage(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size,
                                           @RequestParam(required = false) String roleCode,
                                           @RequestParam(required = false) Integer status,
                                           @RequestParam(required = false) String keyword) {
        return R.ok(systemService.userPage(page, size, roleCode, status, keyword));
    }

    @PostMapping("/user")
    @LogOperation(module = "用户管理", action = "新增用户")
    public R<Long> saveUser(@RequestBody SysUser user) {
        return R.ok(systemService.saveUser(user));
    }

    @PutMapping("/user")
    @LogOperation(module = "用户管理", action = "编辑用户")
    public R<Void> updateUser(@RequestBody SysUser user) {
        systemService.updateUser(user);
        return R.ok();
    }

    @PutMapping("/user/{id}/password")
    @LogOperation(module = "用户管理", action = "重置密码")
    public R<Void> resetPassword(@PathVariable Long id,
                                 @RequestBody(required = false) Map<String, Object> body) {
        String pwd = body == null ? null : String.valueOf(body.getOrDefault("password", ""));
        systemService.resetPassword(id, pwd);
        return R.ok();
    }

    @PutMapping("/user/{id}/status")
    @LogOperation(module = "用户管理", action = "启用/禁用用户")
    public R<Void> userStatus(@PathVariable Long id, @RequestParam Integer status) {
        systemService.changeUserStatus(id, status);
        return R.ok();
    }

    // ---------------- 角色 ----------------

    @GetMapping("/role/list")
    public R<List<Map<String, Object>>> roleList() {
        return R.ok(systemService.roleWithCount());
    }

    @GetMapping("/role/all")
    public R<List<SysRole>> roleAll() {
        return R.ok(systemService.roleList());
    }

    @PostMapping("/role")
    @LogOperation(module = "角色权限", action = "保存角色")
    public R<Void> saveRole(@RequestBody SysRole role) {
        systemService.saveRole(role);
        return R.ok();
    }

    /** 为角色分配菜单 */
    @PutMapping("/role/{code}/menus")
    @LogOperation(module = "角色权限", action = "分配菜单")
    public R<Void> assignMenus(@PathVariable String code, @RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Object> raw = (List<Object>) body.get("menuIds");
        List<Long> ids = raw == null ? List.of()
                : raw.stream().map(o -> Long.valueOf(String.valueOf(o))).collect(java.util.stream.Collectors.toList());
        systemService.assignMenus(code, ids);
        return R.ok();
    }

    @GetMapping("/role/{code}/menus")
    public R<List<Long>> roleMenus(@PathVariable String code) {
        return R.ok(systemService.roleMenuIds(code));
    }

    // ---------------- 菜单 ----------------

    @GetMapping("/menu/list")
    public R<List<SysMenu>> menuList() {
        return R.ok(systemService.menuList());
    }

    @GetMapping("/menu/tree")
    public R<List<SysMenu>> menuTree() {
        return R.ok(systemService.menuTreeAll());
    }

    @PostMapping("/menu")
    @LogOperation(module = "菜单管理", action = "保存菜单")
    public R<Void> saveMenu(@RequestBody SysMenu menu) {
        systemService.saveMenu(menu);
        return R.ok();
    }

    @DeleteMapping("/menu/{id}")
    @LogOperation(module = "菜单管理", action = "删除菜单")
    public R<Void> removeMenu(@PathVariable Long id) {
        systemService.removeMenu(id);
        return R.ok();
    }

    // ---------------- 操作日志 ----------------

    @GetMapping("/log/page")
    public R<PageResult<SysOperationLog>> logPage(@RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size,
                                                  @RequestParam(required = false) String module,
                                                  @RequestParam(required = false)
                                                  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                                  @RequestParam(required = false) String keyword) {
        return R.ok(systemService.logPage(page, size, module, date, keyword));
    }
}
