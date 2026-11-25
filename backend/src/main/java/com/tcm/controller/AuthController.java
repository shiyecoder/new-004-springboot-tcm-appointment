package com.tcm.controller;

import com.tcm.common.LogOperation;
import com.tcm.common.R;
import com.tcm.entity.SysMenu;
import com.tcm.service.AuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 认证与个人中心接口（需求文档 5.2）。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        return R.ok(authService.login(str(body.get("username")), str(body.get("password"))));
    }

    @PostMapping("/logout")
    public R<Void> logout(@RequestAttribute(value = "token", required = false) String token) {
        authService.logout(token);
        return R.ok();
    }

    @GetMapping("/profile")
    public R<Map<String, Object>> profile() {
        return R.ok(authService.profile());
    }

    @PutMapping("/profile")
    @LogOperation(module = "个人中心", action = "修改资料")
    public R<Map<String, Object>> updateProfile(@RequestBody Map<String, Object> body) {
        return R.ok(authService.updateProfile(str(body.get("realName")),
                str(body.get("phone")), str(body.get("avatar"))));
    }

    @PutMapping("/password")
    @LogOperation(module = "个人中心", action = "修改密码")
    public R<Void> password(@RequestBody Map<String, Object> body) {
        authService.changePassword(str(body.get("oldPassword")), str(body.get("newPassword")));
        return R.ok();
    }

    /** 当前角色可见的菜单树，前端据此渲染侧边栏 */
    @GetMapping("/menus")
    public R<List<SysMenu>> menus() {
        return R.ok(authService.menuTree());
    }

    private String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
