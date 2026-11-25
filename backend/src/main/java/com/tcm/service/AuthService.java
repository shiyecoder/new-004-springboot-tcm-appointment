package com.tcm.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tcm.common.BizException;
import com.tcm.common.JwtUtil;
import com.tcm.common.TokenStore;
import com.tcm.common.UserContext;
import com.tcm.entity.SysMenu;
import com.tcm.entity.SysRole;
import com.tcm.entity.SysUser;
import com.tcm.mapper.SysMenuMapper;
import com.tcm.mapper.SysRoleMapper;
import com.tcm.mapper.SysUserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 认证与个人中心：登录、退出、资料、改密、按角色动态菜单。
 *
 * 菜单授权模型：sys_menu.permission 与 sys_role.permissions 按权限点匹配，
 * 角色分配菜单 = 改写该角色的 permissions，不再单独建中间表。
 */
@Service
public class AuthService {

    /** 馆长拥有全部权限，用通配符表示，避免新增菜单后忘配 */
    private static final String WILDCARD = "*";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final JwtUtil jwtUtil;
    private final TokenStore tokenStore;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(SysUserMapper userMapper, SysRoleMapper roleMapper,
                       SysMenuMapper menuMapper, JwtUtil jwtUtil, TokenStore tokenStore) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.jwtUtil = jwtUtil;
        this.tokenStore = tokenStore;
    }

    @Transactional
    public Map<String, Object> login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new BizException(400, "账号和密码不能为空");
        }
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username.trim()).last("limit 1"));
        if (user == null || !encoder.matches(password, user.getPassword())) {
            // 统一提示，避免暴露账号是否存在
            throw new BizException(401, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(403, "该账号已被禁用，请联系馆长");
        }
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);

        String token = jwtUtil.create(user.getId(), user.getUsername(), user.getRoleCode());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("userInfo", toProfile(user));
        data.put("permissions", permissions(user.getRoleCode()));
        return data;
    }

    public void logout(String token) {
        if (token != null) {
            tokenStore.blacklist(token, jwtUtil.remainSeconds(token));
        }
    }

    public Map<String, Object> profile() {
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null) {
            throw new BizException(401, "账号不存在");
        }
        Map<String, Object> data = toProfile(user);
        data.put("permissions", permissions(user.getRoleCode()));
        return data;
    }

    /**
     * 当前角色可见的菜单树。
     * 目录节点本身不带权限点，只要其下有可见子菜单就保留。
     */
    public List<SysMenu> menuTree() {
        String role = UserContext.roleCode();
        List<String> perms = permissions(role);
        boolean all = perms.contains(WILDCARD);

        List<SysMenu> flat = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .eq(SysMenu::getVisible, 1).orderByAsc(SysMenu::getSort));
        List<SysMenu> visible = new ArrayList<>();
        for (SysMenu m : flat) {
            if (all || m.getPermission() == null || m.getPermission().isBlank()
                    || perms.contains(m.getPermission())) {
                visible.add(m);
            }
        }
        // 去掉没有任何可见子项的空目录
        List<SysMenu> roots = buildTree(visible);
        roots.removeIf(r -> r.getPath() == null && (r.getChildren() == null || r.getChildren().isEmpty()));
        return roots;
    }

    @Transactional
    public void changePassword(String oldPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException(400, "新密码至少 6 位");
        }
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null || !encoder.matches(oldPassword == null ? "" : oldPassword, user.getPassword())) {
            throw new BizException(400, "原密码不正确");
        }
        SysUser upd = new SysUser();
        upd.setId(user.getId());
        upd.setPassword(encoder.encode(newPassword));
        userMapper.updateById(upd);
    }

    @Transactional
    public Map<String, Object> updateProfile(String realName, String phone, String avatar) {
        SysUser upd = new SysUser();
        upd.setId(UserContext.userId());
        upd.setRealName(realName);
        upd.setPhone(phone);
        upd.setAvatar(avatar);
        userMapper.updateById(upd);
        return toProfile(userMapper.selectById(UserContext.userId()));
    }

    public Map<String, Object> toProfile(SysUser user) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", user.getId());
        m.put("username", user.getUsername());
        m.put("realName", user.getRealName());
        m.put("phone", user.getPhone());
        m.put("avatar", user.getAvatar());
        m.put("roleCode", user.getRoleCode());
        m.put("roleName", roleName(user.getRoleCode()));
        m.put("lastLoginAt", user.getLastLoginAt());
        return m;
    }

    public String roleName(String code) {
        SysRole role = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, code).last("limit 1"));
        return role == null ? code : role.getName();
    }

    public List<String> permissions(String roleCode) {
        SysRole role = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, roleCode).last("limit 1"));
        if (role == null || role.getPermissions() == null || role.getPermissions().isBlank()) {
            return new ArrayList<>();
        }
        String raw = role.getPermissions().replaceAll("[\\[\\]\"]", "").trim();
        return raw.isEmpty() ? new ArrayList<>() : Arrays.asList(raw.split(","));
    }

    /** 扁平列表 → 两级树（菜单只做两级，层级太深不好用） */
    public static List<SysMenu> buildTree(List<SysMenu> flat) {
        Map<Long, SysMenu> index = new LinkedHashMap<>();
        for (SysMenu m : flat) {
            m.setChildren(new ArrayList<>());
            index.put(m.getId(), m);
        }
        List<SysMenu> roots = new ArrayList<>();
        for (SysMenu m : flat) {
            SysMenu parent = m.getParentId() == null || m.getParentId() == 0
                    ? null : index.get(m.getParentId());
            if (parent == null) {
                roots.add(m);
            } else {
                parent.getChildren().add(m);
            }
        }
        return roots;
    }
}
