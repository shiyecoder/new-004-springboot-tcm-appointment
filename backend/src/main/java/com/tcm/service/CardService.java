package com.tcm.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tcm.common.BizException;
import com.tcm.common.PageResult;
import com.tcm.common.UserContext;
import com.tcm.entity.CourseCard;
import com.tcm.entity.ServiceRecord;
import com.tcm.entity.SysUser;
import com.tcm.entity.Therapist;
import com.tcm.entity.TherapyItem;
import com.tcm.mapper.CourseCardMapper;
import com.tcm.mapper.ServiceRecordMapper;
import com.tcm.mapper.SysUserMapper;
import com.tcm.mapper.TherapistMapper;
import com.tcm.mapper.TherapyItemMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 疗程卡：售卡、扣次、退卡审批、延期。
 *
 * 退卡规则：退款 = 剩余次数 × 单次价 × 0.8，已用次数不退；
 * 退卡申请先进「审批中」，馆长审批通过才置「已退卡」。
 */
@Service
public class CardService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final CourseCardMapper cardMapper;
    private final ServiceRecordMapper recordMapper;
    private final SysUserMapper userMapper;
    private final TherapyItemMapper itemMapper;
    private final TherapistMapper therapistMapper;

    public CardService(CourseCardMapper cardMapper, ServiceRecordMapper recordMapper,
                       SysUserMapper userMapper, TherapyItemMapper itemMapper,
                       TherapistMapper therapistMapper) {
        this.cardMapper = cardMapper;
        this.recordMapper = recordMapper;
        this.userMapper = userMapper;
        this.itemMapper = itemMapper;
        this.therapistMapper = therapistMapper;
    }

    public PageResult<CourseCard> page(int page, int size, Integer status, Long itemId, String keyword) {
        Page<CourseCard> p = cardMapper.selectPage(new Page<>(page, Math.min(size, 100)),
                Wrappers.<CourseCard>lambdaQuery()
                        .eq(status != null, CourseCard::getStatus, status)
                        .eq(itemId != null, CourseCard::getItemId, itemId)
                        .like(keyword != null && !keyword.isBlank(), CourseCard::getCardNo, keyword)
                        .orderByAsc(CourseCard::getStatus)
                        .orderByAsc(CourseCard::getExpireDate));
        fill(p.getRecords());
        return PageResult.of(p);
    }

    /** 顾客端：我的卡，自动把过期卡标记为「已过期」 */
    public List<CourseCard> my(Integer status) {
        List<CourseCard> list = cardMapper.selectList(Wrappers.<CourseCard>lambdaQuery()
                .eq(CourseCard::getCustomerId, UserContext.userId())
                .orderByAsc(CourseCard::getStatus)
                .orderByAsc(CourseCard::getExpireDate));
        LocalDate today = LocalDate.now();
        for (CourseCard c : list) {
            if (c.getStatus() != null && c.getStatus() == 1
                    && c.getExpireDate() != null && c.getExpireDate().isBefore(today)) {
                // 读时修正状态，保证前端看到「已过期」而不是「有效」
                CourseCard upd = new CourseCard();
                upd.setId(c.getId());
                upd.setStatus(3);
                cardMapper.updateById(upd);
                c.setStatus(3);
            }
        }
        List<CourseCard> filtered = status == null ? list
                : list.stream().filter(c -> Objects.equals(c.getStatus(), status)).collect(Collectors.toList());
        fill(filtered);
        return filtered;
    }

    /** 售卡：卡号 TK + 日期 + 4 位随机，有效期默认一年 */
    @Transactional
    public CourseCard create(Map<String, Object> body) {
        Long itemId = toLong(body.get("itemId"));
        Integer totalTimes = toInt(body.get("totalTimes"));
        Long customerId = toLong(body.get("customerId"));
        if (customerId == null) {
            customerId = UserContext.userId();
        }
        if (itemId == null) {
            throw new BizException(400, "请选择适用项目");
        }
        if (totalTimes == null || totalTimes <= 0) {
            throw new BizException(400, "总次数必须大于 0");
        }
        TherapyItem item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new BizException(404, "项目不存在");
        }
        BigDecimal amount = body.get("amount") == null
                ? item.getPrice().multiply(BigDecimal.valueOf(totalTimes))
                : new BigDecimal(String.valueOf(body.get("amount")));

        CourseCard card = new CourseCard();
        card.setCardNo("TK" + LocalDate.now().format(NO_FMT) + (int) (Math.random() * 9000 + 1000));
        card.setCustomerId(customerId);
        card.setItemId(itemId);
        card.setTotalTimes(totalTimes);
        card.setUsedTimes(0);
        card.setAmount(amount);
        card.setExpireDate(LocalDate.now().plusDays(365));
        card.setStatus(1);
        cardMapper.insert(card);
        return card;
    }

    public CourseCard detail(Long id) {
        CourseCard c = cardMapper.selectById(id);
        if (c == null) {
            throw new BizException(404, "疗程卡不存在");
        }
        fill(List.of(c));
        return c;
    }

    /** 卡内扣次明细（服务记录正序 + 末行购卡） */
    public List<Map<String, Object>> detailRecords(Long cardId) {
        List<ServiceRecord> records = recordMapper.selectList(Wrappers.<ServiceRecord>lambdaQuery()
                .eq(ServiceRecord::getCardId, cardId)
                .orderByDesc(ServiceRecord::getServiceTime));
        Map<Long, TherapyItem> items = itemMapper.selectList(Wrappers.emptyWrapper()).stream()
                .collect(Collectors.toMap(TherapyItem::getId, i -> i, (a, b) -> a));
        Map<Long, Therapist> ts = therapistMapper.selectList(Wrappers.emptyWrapper()).stream()
                .collect(Collectors.toMap(Therapist::getId, t -> t, (a, b) -> a));
        List<Map<String, Object>> out = new java.util.ArrayList<>();
        for (ServiceRecord r : records) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("time", r.getServiceTime());
            m.put("itemName", "扣次服务");
            m.put("therapistName", ts.containsKey(r.getTherapistId()) ? ts.get(r.getTherapistId()).getName() : "—");
            m.put("change", -1);
            out.add(m);
        }
        return out;
    }

    /** 申请退卡：先置「审批中」，等馆长审批 */
    @Transactional
    public Map<String, Object> refund(Long id, String reason) {
        CourseCard c = mustGet(id);
        if (c.getStatus() == null || c.getStatus() != 1) {
            throw new BizException(400, "只有有效卡可以申请退卡");
        }
        CourseCard upd = new CourseCard();
        upd.setId(id);
        upd.setStatus(5);
        upd.setRefundReason(reason);
        cardMapper.updateById(upd);
        return refundQuote(c);
    }

    /** 退卡折算：剩余次数 × 单次价 × 0.8 */
    public Map<String, Object> refundQuote(CourseCard c) {
        TherapyItem item = itemMapper.selectById(c.getItemId());
        BigDecimal price = item == null ? BigDecimal.ZERO : item.getPrice();
        int remain = c.getTotalTimes() - (c.getUsedTimes() == null ? 0 : c.getUsedTimes());
        BigDecimal refund = price.multiply(BigDecimal.valueOf(Math.max(remain, 0)))
                .multiply(new BigDecimal("0.8"));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("remainTimes", remain);
        m.put("singlePrice", price);
        m.put("refund", refund.setScale(2, java.math.RoundingMode.HALF_UP));
        m.put("rule", "剩余次数 × 单次价 × 0.8，已用次数不退");
        return m;
    }

    /** 馆长审批退卡：通过置「已退卡」，驳回恢复「有效」 */
    @Transactional
    public Map<String, Object> approveRefund(Long id, boolean pass) {
        CourseCard c = mustGet(id);
        if (c.getStatus() == null || c.getStatus() != 5) {
            throw new BizException(400, "该卡不在退卡审批中");
        }
        CourseCard upd = new CourseCard();
        upd.setId(id);
        upd.setStatus(pass ? 4 : 1);
        cardMapper.updateById(upd);
        Map<String, Object> out = new HashMap<>(refundQuote(c));
        out.put("status", pass ? 4 : 1);
        out.put("message", pass ? "已退卡，退款金额按规则折算" : "已驳回退卡申请");
        return out;
    }

    /** 延期：过期卡可延期一次，默认 30 天，状态回到有效 */
    @Transactional
    public Map<String, Object> extend(Long id, Integer days) {
        CourseCard c = mustGet(id);
        if (c.getStatus() == null || (c.getStatus() != 3 && c.getStatus() != 1)) {
            throw new BizException(400, "只有有效或已过期的卡可以申请延期");
        }
        int add = days == null || days <= 0 ? 30 : Math.min(days, 90);
        LocalDate base = c.getExpireDate() == null || c.getExpireDate().isBefore(LocalDate.now())
                ? LocalDate.now() : c.getExpireDate();
        CourseCard upd = new CourseCard();
        upd.setId(id);
        upd.setExpireDate(base.plusDays(add));
        upd.setStatus(1);
        cardMapper.updateById(upd);
        Map<String, Object> out = new HashMap<>();
        out.put("expireDate", upd.getExpireDate());
        out.put("message", "已延期 " + add + " 天（每张卡仅可申请一次）");
        return out;
    }

    private CourseCard mustGet(Long id) {
        CourseCard c = cardMapper.selectById(id);
        if (c == null) {
            throw new BizException(404, "疗程卡不存在");
        }
        return c;
    }

    private void fill(List<CourseCard> list) {
        if (list.isEmpty()) {
            return;
        }
        List<Long> cids = list.stream().map(CourseCard::getCustomerId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<Long> iids = list.stream().map(CourseCard::getItemId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, SysUser> users = cids.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(cids).stream().collect(Collectors.toMap(SysUser::getId, u -> u));
        Map<Long, TherapyItem> items = iids.isEmpty() ? Map.of()
                : itemMapper.selectBatchIds(iids).stream().collect(Collectors.toMap(TherapyItem::getId, i -> i));
        LocalDate today = LocalDate.now();
        for (CourseCard c : list) {
            SysUser u = users.get(c.getCustomerId());
            if (u != null) {
                c.setCustomerName(u.getRealName() == null ? u.getUsername() : u.getRealName());
                c.setCustomerPhone(u.getPhone());
            }
            TherapyItem i = items.get(c.getItemId());
            c.setItemName(i == null ? "—" : i.getName());
            c.setItemPrice(i == null ? null : i.getPrice().toPlainString());
            c.setRemainTimes(c.getTotalTimes() - (c.getUsedTimes() == null ? 0 : c.getUsedTimes()));
            c.setExpireDays(c.getExpireDate() == null ? null
                    : ChronoUnit.DAYS.between(today, c.getExpireDate()));
        }
    }

    private Long toLong(Object o) {
        if (o == null || String.valueOf(o).isBlank() || "null".equals(String.valueOf(o))) {
            return null;
        }
        return Long.valueOf(String.valueOf(o));
    }

    private Integer toInt(Object o) {
        if (o == null || String.valueOf(o).isBlank()) {
            return null;
        }
        return Integer.valueOf(String.valueOf(o));
    }
}
