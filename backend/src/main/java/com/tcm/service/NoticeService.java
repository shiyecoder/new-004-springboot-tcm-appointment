package com.tcm.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tcm.common.BizException;
import com.tcm.common.PageResult;
import com.tcm.common.UserContext;
import com.tcm.entity.SysNotice;
import com.tcm.entity.SysUser;
import com.tcm.mapper.SysNoticeMapper;
import com.tcm.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 站内公告：草稿 → 发布 → 下线，可按角色定向推送。
 */
@Service
public class NoticeService {

    private final SysNoticeMapper noticeMapper;
    private final SysUserMapper userMapper;

    public NoticeService(SysNoticeMapper noticeMapper, SysUserMapper userMapper) {
        this.noticeMapper = noticeMapper;
        this.userMapper = userMapper;
    }

    public PageResult<SysNotice> page(int page, int size, Integer status, String targetRole) {
        Page<SysNotice> p = noticeMapper.selectPage(new Page<>(page, Math.min(size, 100)),
                Wrappers.<SysNotice>lambdaQuery()
                        .eq(status != null, SysNotice::getPublishStatus, status)
                        .eq(targetRole != null && !targetRole.isBlank(), SysNotice::getTargetRole, targetRole)
                        .orderByDesc(SysNotice::getPublishStatus)
                        .orderByDesc(SysNotice::getCreateTime));
        fill(p.getRecords());
        return PageResult.of(p);
    }

    /** 顾客端/门户：只返回已发布且面向本人角色或全体的公告 */
    public List<SysNotice> published() {
        String role = UserContext.getOrNull() == null ? null : UserContext.roleCode();
        List<SysNotice> list = noticeMapper.selectList(Wrappers.<SysNotice>lambdaQuery()
                .eq(SysNotice::getPublishStatus, 1)
                .orderByDesc(SysNotice::getPublishAt));
        list = list.stream()
                .filter(n -> n.getTargetRole() == null || n.getTargetRole().isBlank()
                        || n.getTargetRole().equals(role))
                .collect(Collectors.toList());
        fill(list);
        return list;
    }

    @Transactional
    public Long save(SysNotice n) {
        if (n.getTitle() == null || n.getTitle().isBlank()) {
            throw new BizException(400, "公告标题不能为空");
        }
        if (n.getContent() == null || n.getContent().isBlank()) {
            throw new BizException(400, "公告正文不能为空");
        }
        n.setId(null);
        if (n.getPublishStatus() == null) {
            n.setPublishStatus(0);
        }
        n.setCreateBy(UserContext.userId());
        noticeMapper.insert(n);
        return n.getId();
    }

    @Transactional
    public void update(SysNotice n) {
        if (n.getId() == null) {
            throw new BizException(400, "缺少公告 ID");
        }
        noticeMapper.updateById(n);
    }

    /** 发布 / 下线：发布时写入发布时间 */
    @Transactional
    public void changeStatus(Long id, Integer status) {
        SysNotice n = noticeMapper.selectById(id);
        if (n == null) {
            throw new BizException(404, "公告不存在");
        }
        SysNotice upd = new SysNotice();
        upd.setId(id);
        upd.setPublishStatus(status);
        if (status == 1) {
            upd.setPublishAt(LocalDateTime.now());
        }
        noticeMapper.updateById(upd);
    }

    @Transactional
    public void remove(Long id) {
        noticeMapper.deleteById(id);
    }

    private void fill(List<SysNotice> list) {
        if (list.isEmpty()) {
            return;
        }
        List<Long> ids = list.stream().map(SysNotice::getCreateBy).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, SysUser> users = ids.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(SysUser::getId, u -> u));
        for (SysNotice n : list) {
            SysUser u = users.get(n.getCreateBy());
            n.setCreateByName(u == null ? "系统" : (u.getRealName() == null ? u.getUsername() : u.getRealName()));
        }
    }
}
