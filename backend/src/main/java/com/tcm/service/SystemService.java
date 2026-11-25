package com.tcm.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tcm.common.BizException;
import com.tcm.common.PageResult;
import com.tcm.entity.SysMenu;
import com.tcm.entity.SysOperationLog;
import com.tcm.entity.SysRole;
import com.tcm.entity.SysUser;
import com.tcm.mapper.SysMenuMapper;
import com.tcm.mapper.SysOperationLogMapper;
import com.tcm.mapper.SysRoleMapper;
import com.tcm.mapper.SysUserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 系统管理：用户、角色与菜单分配、操作日志。
 *
 * 菜单分配实现：勾选的菜单权限点写入 sys_role.permissions，
 * 登录后 /api/auth/menus 按权限点过滤，达到「菜单按角色动态获取」。
 */
@Service
public class SystemService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysOperationLogMapper logMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public SystemService(SysUserMapper userMapper, SysRoleMapper roleMapper,
                         SysMenuMapper menuMapper, SysOperationLogMapper logMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.logMapper = logMapper;
    }

    // ---------------- 用户 ----------------

    public PageResult<SysUser> userPage(int page, int size, String roleCode, Integer status, String keyword) {
        Page<SysUser> p = userMapper.selectPage(new Page<>(page, Math.min(size, 100)),
                Wrappers.<SysUser>lambdaQuery()
                        .eq(roleCode != null && !roleCode.isBlank(), SysUser::getRoleCode, roleCode)
                        .eq(status != null, SysUser::getStatus, status)
                        .and(keyword != null && !keyword.isBlank(), w -> w
                                .like(SysUser::getUsername, keyword)
                                .or().like(SysUser::getRealName, keyword)
                                .or().like(SysUser::getPhone, keyword))
                        .orderByAsc(SysUser::getRoleCode)
                        .orderByDesc(SysUser::getId));
        Map<String, String> roles = roleMap();
        p.getRecords().forEach(u -> {
            u.setPassword(null);
            u.setRoleName(roles.getOrDefault(u.getRoleCode(), u.getRoleCode()));
        });
        return PageResult.of(p);
    }

    @Transactional
    public Long saveUser(SysUser u) {
        if (u.getUsername() == null || u.getUsername().isBlank()) {
            throw new BizException(400, "登录账号不能为空");
        }
        if (u.getRoleCode() == null || u.getRoleCode().isBlank()) {
            throw new BizException(400, "请选择角色");
        }
        Long exists = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, u.getUsername()));
        if (exists != null && exists > 0) {
            throw new BizException(400, "该账号已存在");
        }
        u.setId(null);
        u.setPassword(encoder.encode(u.getPassword() == null || u.getPassword().isBlank()
                ? "123456" : u.getPassword()));
        if (u.getStatus() == null) {
            u.setStatus(1);
        }
        userMapper.insert(u);
        return u.getId();
    }

    @Transactional
    public void updateUser(SysUser u) {
        if (u.getId() == null) {
            throw new BizException(400, "缺少用户 ID");
        }
        // 资料编辑不允许改密码，改密走 resetPassword
        u.setPassword(null);
        userMapper.updateById(u);
    }

    @Transactional
    public void resetPassword(Long id, String password) {
        SysUser upd = new SysUser();
        upd.setId(id);
        upd.setPassword(encoder.encode(password == null || password.isBlank() ? "123456" : password));
        userMapper.updateById(upd);
    }

    @Transactional
    public void changeUserStatus(Long id, Integer status) {
        SysUser upd = new SysUser();
        upd.setId(id);
        upd.setStatus(status);
        userMapper.updateById(upd);
    }

    // ---------------- 角色 ----------------

    public List<SysRole> roleList() {
        List<SysRole> list = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery().orderByAsc(SysRole::getId));
        Map<String, Long> counts = userMapper.selectList(Wrappers.emptyWrapper()).stream()
                .collect(Collectors.groupingBy(SysUser::getRoleCode, Collectors.counting()));
        for (SysRole r : list) {
            r.setRemark(r.getRemark() == null ? "" : r.getRemark());
        }
        return list;
    }

    /** 角色列表 + 人数，供角色管理页展示 */
    public List<Map<String, Object>> roleWithCount() {
        List<SysRole> list = roleList();
        Map<String, Long> counts = userMapper.selectList(Wrappers.emptyWrapper()).stream()
                .filter(u -> u.getRoleCode() != null)
                .collect(Collectors.groupingBy(SysUser::getRoleCode, Collectors.counting()));
        List<Map<String, Object>> out = new ArrayList<>();
        for (SysRole r : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("code", r.getCode());
            m.put("name", r.getName());
            m.put("permissions", r.getPermissions());
            m.put("remark", r.getRemark());
            m.put("userCount", counts.getOrDefault(r.getCode(), 0L));
            out.add(m);
        }
        return out;
    }

    @Transactional
    public void saveRole(SysRole r) {
        if (r.getName() == null || r.getName().isBlank()) {
            throw new BizException(400, "角色名称不能为空");
        }
        if (r.getId() == null) {
            if (r.getCode() == null || r.getCode().isBlank()) {
                throw new BizException(400, "角色编码不能为空");
            }
            Long exists = roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery()
                    .eq(SysRole::getCode, r.getCode()));
            if (exists != null && exists > 0) {
                throw new BizException(400, "角色编码已存在");
            }
            roleMapper.insert(r);
        } else {
            roleMapper.updateById(r);
        }
    }

    /**
     * 为角色分配菜单：把所选菜单（含父级）的权限点写回角色的 permissions。
     * 馆长固定全权限，不允许收窄，避免把自己锁在外面。
     */
    @Transactional
    public void assignMenus(String roleCode, List<Long> menuIds) {
        if ("manager".equals(roleCode)) {
            throw new BizException(400, "馆长为超级角色，默认拥有全部菜单，无需分配");
        }
        SysRole role = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, roleCode).last("limit 1"));
        if (role == null) {
            throw new BizException(404, "角色不存在");
        }
        List<SysMenu> menus = menuIds == null || menuIds.isEmpty()
                ? List.of() : menuMapper.selectBatchIds(menuIds);
        // 只保留非空权限点，去重
        String perms = menus.stream().map(SysMenu::getPermission)
                .filter(Objects::nonNull).filter(s -> !s.isBlank())
                .distinct()
                .collect(Collectors.joining(","));
        SysRole upd = new SysRole();
        upd.setId(role.getId());
        upd.setPermissions(perms);
        roleMapper.updateById(upd);
    }

    /** 当前角色已分配的菜单 ID（勾选框回显） */
    public List<Long> roleMenuIds(String roleCode) {
        SysRole role = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, roleCode).last("limit 1"));
        if (role == null) {
            return List.of();
        }
        // 馆长与通配权限（权限点里恰好有一项 "*"）默认拥有全部菜单；
        // 注意不能用 contains("*")，否则 "appointment:*" 这类也会被误判为全权限
        boolean wildcard = false;
        if (role.getPermissions() != null) {
            // 库里存的是 JSON 数组字符串形如 ["a","b"]，逐个字符去掉括号与引号再拆分
            String norm = role.getPermissions().replace("[", "").replace("]", "").replace("\"", "");
            for (String p : norm.split(",")) {
                if ("*".equals(p.trim())) {
                    wildcard = true;
                    break;
                }
            }
        }
        if ("manager".equals(roleCode) || wildcard) {
            return menuMapper.selectList(Wrappers.emptyWrapper()).stream()
                    .map(SysMenu::getId).collect(Collectors.toList());
        }
        if (role.getPermissions() == null || role.getPermissions().isBlank()) {
            return List.of();
        }
        List<String> perms = List.of(role.getPermissions().replaceAll("[\\[\\]\"]", "").split(","));
        return menuMapper.selectList(Wrappers.emptyWrapper()).stream()
                .filter(m -> m.getPermission() != null && perms.contains(m.getPermission()))
                .map(SysMenu::getId).collect(Collectors.toList());
    }

    // ---------------- 菜单 ----------------

    public List<SysMenu> menuList() {
        return menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .orderByAsc(SysMenu::getSort).orderByAsc(SysMenu::getId));
    }

    public List<SysMenu> menuTreeAll() {
        return AuthService.buildTree(menuList());
    }

    @Transactional
    public void saveMenu(SysMenu m) {
        if (m.getName() == null || m.getName().isBlank()) {
            throw new BizException(400, "菜单名称不能为空");
        }
        if (m.getId() == null) {
            if (m.getParentId() == null) {
                m.setParentId(0L);
            }
            if (m.getSort() == null) {
                m.setSort(99);
            }
            if (m.getVisible() == null) {
                m.setVisible(1);
            }
            menuMapper.insert(m);
        } else {
            menuMapper.updateById(m);
        }
    }

    @Transactional
    public void removeMenu(Long id) {
        Long children = menuMapper.selectCount(Wrappers.<SysMenu>lambdaQuery().eq(SysMenu::getParentId, id));
        if (children != null && children > 0) {
            throw new BizException(400, "请先删除该目录下的子菜单");
        }
        menuMapper.deleteById(id);
    }

    // ---------------- 操作日志 ----------------

    public PageResult<SysOperationLog> logPage(int page, int size, String module,
                                               LocalDate date, String keyword) {
        Page<SysOperationLog> p = logMapper.selectPage(new Page<>(page, Math.min(size, 100)),
                Wrappers.<SysOperationLog>lambdaQuery()
                        .eq(module != null && !module.isBlank(), SysOperationLog::getModule, module)
                        .ge(date != null, SysOperationLog::getCreateTime,
                                date == null ? null : date.atStartOfDay())
                        .lt(date != null, SysOperationLog::getCreateTime,
                                date == null ? null : date.plusDays(1).atStartOfDay())
                        .like(keyword != null && !keyword.isBlank(), SysOperationLog::getRequestUri, keyword)
                        .orderByDesc(SysOperationLog::getCreateTime));
        List<Long> ids = p.getRecords().stream().map(SysOperationLog::getOperatorId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, SysUser> users = ids.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(SysUser::getId, u -> u));
        p.getRecords().forEach(r -> {
            SysUser u = users.get(r.getOperatorId());
            r.setOperatorName(u == null ? "—" : (u.getRealName() == null ? u.getUsername() : u.getRealName()));
        });
        return PageResult.of(p);
    }

    private Map<String, String> roleMap() {
        return roleMapper.selectList(Wrappers.emptyWrapper()).stream()
                .collect(Collectors.toMap(SysRole::getCode, SysRole::getName, (a, b) -> a));
    }
}
