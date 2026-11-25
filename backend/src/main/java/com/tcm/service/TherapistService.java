package com.tcm.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tcm.common.BizException;
import com.tcm.common.PageResult;
import com.tcm.entity.Therapist;
import com.tcm.entity.TherapyItem;
import com.tcm.mapper.TherapistMapper;
import com.tcm.mapper.TherapyItemMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 技师档案：资质、擅长项目、星级；离职后不可再被预约。
 */
@Service
public class TherapistService {

    private final TherapistMapper therapistMapper;
    private final TherapyItemMapper itemMapper;

    public TherapistService(TherapistMapper therapistMapper, TherapyItemMapper itemMapper) {
        this.therapistMapper = therapistMapper;
        this.itemMapper = itemMapper;
    }

    public PageResult<Therapist> page(int page, int size, Integer status, String keyword) {
        Page<Therapist> p = therapistMapper.selectPage(new Page<>(page, Math.min(size, 100)),
                Wrappers.<Therapist>lambdaQuery()
                        .eq(status != null, Therapist::getStatus, status)
                        .like(keyword != null && !keyword.isBlank(), Therapist::getName, keyword)
                        .orderByDesc(Therapist::getStatus)
                        .orderByDesc(Therapist::getStar));
        fillSkills(p.getRecords());
        return PageResult.of(p);
    }

    /** 在职技师下拉 */
    public List<Map<String, Object>> options() {
        List<Therapist> list = therapistMapper.selectList(Wrappers.<Therapist>lambdaQuery()
                .eq(Therapist::getStatus, 1).orderByDesc(Therapist::getStar));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Therapist t : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("name", t.getName());
            m.put("star", t.getStar());
            m.put("avatar", t.getAvatar());
            out.add(m);
        }
        return out;
    }

    /**
     * 顾客端：可约技师列表（只返回在职且擅长该项目的技师，附带星级与简介）。
     */
    public List<Map<String, Object>> available(Long itemId) {
        List<Therapist> all = therapistMapper.selectList(Wrappers.<Therapist>lambdaQuery()
                .eq(Therapist::getStatus, 1).orderByDesc(Therapist::getStar));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Therapist t : all) {
            // skills 存项目 ID，逗号分隔；为空表示不限
            if (itemId != null && t.getSkills() != null && !t.getSkills().isBlank()) {
                List<String> ids = List.of(t.getSkills().split(","));
                if (!ids.contains(String.valueOf(itemId))) {
                    continue;
                }
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("name", t.getName());
            m.put("star", t.getStar());
            m.put("avatar", t.getAvatar());
            m.put("intro", t.getIntro());
            m.put("skills", t.getSkills());
            out.add(m);
        }
        return out;
    }

    public Therapist detail(Long id) {
        Therapist t = therapistMapper.selectById(id);
        if (t == null) {
            throw new BizException(404, "技师不存在");
        }
        List<Therapist> one = List.of(t);
        fillSkills(one);
        return t;
    }

    @Transactional
    public Long save(Therapist t) {
        if (t.getName() == null || t.getName().isBlank()) {
            throw new BizException(400, "技师姓名不能为空");
        }
        t.setId(null);
        if (t.getStar() == null) {
            t.setStar(new java.math.BigDecimal("5.00"));
        }
        if (t.getStatus() == null) {
            t.setStatus(1);
        }
        therapistMapper.insert(t);
        return t.getId();
    }

    @Transactional
    public void update(Therapist t) {
        if (t.getId() == null) {
            throw new BizException(400, "缺少技师 ID");
        }
        therapistMapper.updateById(t);
    }

    /** 离职：状态置 0，历史预约与记录保留 */
    @Transactional
    public void leave(Long id) {
        Therapist t = therapistMapper.selectById(id);
        if (t == null) {
            throw new BizException(404, "技师不存在");
        }
        Therapist upd = new Therapist();
        upd.setId(id);
        upd.setStatus(0);
        therapistMapper.updateById(upd);
    }

    /** 把 skills 里的项目 ID 换成名称，列表直接展示 */
    private void fillSkills(List<Therapist> list) {
        if (list.isEmpty()) {
            return;
        }
        List<TherapyItem> items = itemMapper.selectList(Wrappers.emptyWrapper());
        Map<String, String> nameById = items.stream()
                .collect(Collectors.toMap(i -> String.valueOf(i.getId()), TherapyItem::getName, (a, b) -> a));
        for (Therapist t : list) {
            if (t.getSkills() == null || t.getSkills().isBlank()) {
                t.setSkillNames("不限");
                t.setItemCount(nameById.size());
                continue;
            }
            String names = List.of(t.getSkills().split(",")).stream()
                    .map(id -> nameById.getOrDefault(id.trim(), ""))
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.joining("、"));
            t.setSkillNames(names.isEmpty() ? "不限" : names);
            t.setItemCount(List.of(t.getSkills().split(",")).size());
        }
    }
}
