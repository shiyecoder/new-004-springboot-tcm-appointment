package com.tcm.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tcm.common.BizException;
import com.tcm.common.PageResult;
import com.tcm.entity.TherapyItem;
import com.tcm.mapper.TherapyItemMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 理疗项目：后台增删改查 + 顾客端浏览。
 * 下架项目不再出现在顾客端，但历史预约仍可查看项目名。
 */
@Service
public class ItemService {

    private final TherapyItemMapper itemMapper;

    public ItemService(TherapyItemMapper itemMapper) {
        this.itemMapper = itemMapper;
    }

    public PageResult<TherapyItem> page(int page, int size, String category,
                                        Integer status, String keyword) {
        Page<TherapyItem> p = itemMapper.selectPage(new Page<>(page, Math.min(size, 100)),
                Wrappers.<TherapyItem>lambdaQuery()
                        .eq(category != null && !category.isBlank(), TherapyItem::getCategory, category)
                        .eq(status != null, TherapyItem::getStatus, status)
                        .and(keyword != null && !keyword.isBlank(), w -> w
                                .like(TherapyItem::getName, keyword)
                                .or().like(TherapyItem::getIndication, keyword))
                        .orderByAsc(TherapyItem::getCategory)
                        .orderByDesc(TherapyItem::getId));
        p.getRecords().forEach(this::fillCover);
        return PageResult.of(p);
    }

    /** 顾客端：只返回上架项目 */
    public List<TherapyItem> list(String category, String keyword, String indication) {
        List<TherapyItem> list = itemMapper.selectList(Wrappers.<TherapyItem>lambdaQuery()
                .eq(TherapyItem::getStatus, 1)
                .eq(category != null && !category.isBlank(), TherapyItem::getCategory, category)
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(TherapyItem::getName, keyword)
                        .or().like(TherapyItem::getIndication, keyword))
                .like(indication != null && !indication.isBlank(),
                        TherapyItem::getIndication, indication)
                .orderByAsc(TherapyItem::getCategory)
                .orderByDesc(TherapyItem::getId));
        list.forEach(this::fillCover);
        return list;
    }

    public TherapyItem detail(Long id) {
        TherapyItem item = itemMapper.selectById(id);
        if (item == null) {
            throw new BizException(404, "项目不存在");
        }
        fillCover(item);
        return item;
    }

    @Transactional
    public Long save(TherapyItem item) {
        validate(item);
        item.setId(null);
        if (item.getStatus() == null) {
            item.setStatus(1);
        }
        itemMapper.insert(item);
        return item.getId();
    }

    @Transactional
    public void update(TherapyItem item) {
        if (item.getId() == null) {
            throw new BizException(400, "缺少项目 ID");
        }
        validate(item);
        itemMapper.updateById(item);
    }

    @Transactional
    public void remove(Long id) {
        itemMapper.deleteById(id);
    }

    @Transactional
    public void changeStatus(Long id, Integer status) {
        TherapyItem upd = new TherapyItem();
        upd.setId(id);
        upd.setStatus(status);
        itemMapper.updateById(upd);
    }

    private void validate(TherapyItem item) {
        if (item.getName() == null || item.getName().isBlank()) {
            throw new BizException(400, "项目名称不能为空");
        }
        if (item.getDuration() == null || item.getDuration() <= 0) {
            throw new BizException(400, "单次时长必须大于 0 分钟");
        }
        if (item.getPrice() == null || item.getPrice().signum() < 0) {
            throw new BizException(400, "单次价格不能为负");
        }
    }

    /** 配图统一走 /uploads 相对路径；为空时给默认图，避免列表出现破图 */
    private void fillCover(TherapyItem item) {
        if (item.getCover() == null || item.getCover().isBlank()) {
            item.setCover("/uploads/seed/item/01.jpg");
        }
        item.setCoverUrl(item.getCover());
    }
}
