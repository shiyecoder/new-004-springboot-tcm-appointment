package com.tcm.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tcm.common.BizException;
import com.tcm.common.PageResult;
import com.tcm.common.UserContext;
import com.tcm.entity.Appointment;
import com.tcm.entity.CourseCard;
import com.tcm.entity.Schedule;
import com.tcm.entity.ServiceRecord;
import com.tcm.entity.SysUser;
import com.tcm.entity.Therapist;
import com.tcm.entity.TherapyItem;
import com.tcm.mapper.AppointmentMapper;
import com.tcm.mapper.CourseCardMapper;
import com.tcm.mapper.ScheduleMapper;
import com.tcm.mapper.ServiceRecordMapper;
import com.tcm.mapper.SysUserMapper;
import com.tcm.mapper.TherapistMapper;
import com.tcm.mapper.TherapyItemMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 预约单：下单、改约、取消、爽约、到店核销。
 *
 * 关键业务规则（需求文档 3.5）：
 * 1) 同一技师同一时段只能有一个有效预约 —— 由 Schedule 状态 0→1 乐观占用保证
 * 2) 疗程卡过期不可核销，可申请延期一次（馆长审批）
 * 3) 开始前 2 小时内取消视为爽约，扣 1 次
 * 4) 退卡按剩余次数 × 单次价 × 0.8 折算
 */
@Service
public class AppointmentService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final AppointmentMapper appointMapper;
    private final ScheduleMapper scheduleMapper;
    private final CourseCardMapper cardMapper;
    private final ServiceRecordMapper recordMapper;
    private final SysUserMapper userMapper;
    private final TherapyItemMapper itemMapper;
    private final TherapistMapper therapistMapper;
    private final ScheduleService scheduleService;

    public AppointmentService(AppointmentMapper appointMapper, ScheduleMapper scheduleMapper,
                              CourseCardMapper cardMapper, ServiceRecordMapper recordMapper,
                              SysUserMapper userMapper, TherapyItemMapper itemMapper,
                              TherapistMapper therapistMapper, ScheduleService scheduleService) {
        this.appointMapper = appointMapper;
        this.scheduleMapper = scheduleMapper;
        this.cardMapper = cardMapper;
        this.recordMapper = recordMapper;
        this.userMapper = userMapper;
        this.itemMapper = itemMapper;
        this.therapistMapper = therapistMapper;
        this.scheduleService = scheduleService;
    }

    public PageResult<Appointment> page(int page, int size, Integer status, LocalDate date,
                                        Long therapistId, String keyword) {
        Page<Appointment> p = appointMapper.selectPage(new Page<>(page, Math.min(size, 100)),
                Wrappers.<Appointment>lambdaQuery()
                        .eq(status != null, Appointment::getStatus, status)
                        .eq(date != null, Appointment::getAppointDate, date)
                        .eq(therapistId != null, Appointment::getTherapistId, therapistId)
                        .like(keyword != null && !keyword.isBlank(), Appointment::getAppointNo, keyword)
                        .orderByDesc(Appointment::getAppointDate)
                        .orderByDesc(Appointment::getId));
        fill(p.getRecords());
        // 关键词也支持按顾客手机号搜索
        if (keyword != null && !keyword.isBlank() && p.getRecords().isEmpty()) {
            List<SysUser> users = userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                    .like(SysUser::getPhone, keyword).or().like(SysUser::getRealName, keyword));
            if (!users.isEmpty()) {
                List<Long> ids = users.stream().map(SysUser::getId).collect(Collectors.toList());
                Page<Appointment> p2 = appointMapper.selectPage(new Page<>(page, Math.min(size, 100)),
                        Wrappers.<Appointment>lambdaQuery()
                                .in(Appointment::getCustomerId, ids)
                                .eq(status != null, Appointment::getStatus, status)
                                .eq(date != null, Appointment::getAppointDate, date)
                                .orderByDesc(Appointment::getId));
                fill(p2.getRecords());
                return PageResult.of(p2);
            }
        }
        return PageResult.of(p);
    }

    /** 顾客端：我的预约 */
    public List<Appointment> my(Integer status) {
        List<Appointment> list = appointMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getCustomerId, UserContext.userId())
                .eq(status != null, Appointment::getStatus, status)
                .orderByDesc(Appointment::getAppointDate)
                .orderByDesc(Appointment::getId));
        fill(list);
        return list;
    }

    public Appointment detail(Long id) {
        Appointment a = appointMapper.selectById(id);
        if (a == null) {
            throw new BizException(404, "预约单不存在");
        }
        fill(List.of(a));
        return a;
    }

    /**
     * 创建预约。
     * 顾客自己下单时 customerId 取登录人；前台代客预约时由入参指定。
     */
    @Transactional
    public Map<String, Object> create(Map<String, Object> body) {
        Long itemId = toLong(body.get("itemId"));
        Long therapistId = toLong(body.get("therapistId"));
        Long scheduleId = toLong(body.get("scheduleId"));
        Long cardId = toLong(body.get("cardId"));
        Long customerId = toLong(body.get("customerId"));

        if (customerId == null) {
            customerId = UserContext.userId();
        }
        if (itemId == null || therapistId == null || scheduleId == null) {
            throw new BizException(400, "项目、技师与时段都不能为空");
        }
        TherapyItem item = itemMapper.selectById(itemId);
        if (item == null || item.getStatus() == null || item.getStatus() != 1) {
            throw new BizException(400, "该项目已下架，无法预约");
        }
        Therapist t = therapistMapper.selectById(therapistId);
        if (t == null || t.getStatus() == null || t.getStatus() != 1) {
            throw new BizException(400, "该技师不在岗，无法预约");
        }

        // 占用时段（并发下第二个请求会因状态已变而失败）
        Schedule slot = scheduleService.occupy(scheduleId);

        // 有卡则校验卡的可用性，下单阶段不扣次，核销时才扣
        if (cardId != null) {
            CourseCard card = cardMapper.selectById(cardId);
            checkCardUsable(card, itemId);
        }

        Appointment a = new Appointment();
        a.setAppointNo("AP" + LocalDateTime.now().format(NO_FMT) + (int) (Math.random() * 90 + 10));
        a.setCustomerId(customerId);
        a.setTherapistId(therapistId);
        a.setItemId(itemId);
        a.setScheduleId(scheduleId);
        a.setCardId(cardId);
        a.setAppointDate(slot.getWorkDate());
        a.setStatus(0);
        a.setRemark((String) body.getOrDefault("remark", null));
        appointMapper.insert(a);

        Map<String, Object> out = new HashMap<>();
        out.put("id", a.getId());
        out.put("appointNo", a.getAppointNo());
        out.put("appointDate", a.getAppointDate());
        out.put("startTime", slot.getStartTime());
        return out;
    }

    /**
     * 取消预约：开始前 2 小时内取消算爽约（扣 1 次），否则直接释放时段。
     */
    @Transactional
    public Map<String, Object> cancel(Long id, String reason) {
        Appointment a = mustGet(id);
        if (a.getStatus() != 0) {
            throw new BizException(400, "只有待服务的预约可以取消");
        }
        boolean late = isWithin2Hours(a);
        if (late && a.getCardId() != null) {
            deductOnce(a.getCardId());
        }
        Appointment upd = new Appointment();
        upd.setId(id);
        upd.setStatus(late ? 3 : 2);
        if (reason != null && !reason.isBlank()) {
            upd.setRemark(reason);
        }
        appointMapper.updateById(upd);
        scheduleService.release(a.getScheduleId());

        Map<String, Object> out = new HashMap<>();
        out.put("status", late ? 3 : 2);
        out.put("late", late);
        out.put("message", late ? "已按爽约处理，扣减 1 次" : "已取消，时段已释放");
        return out;
    }

    /** 改约：换到同技师的其他空闲时段，原时段释放 */
    @Transactional
    public void reschedule(Long id, Long newScheduleId) {
        Appointment a = mustGet(id);
        if (a.getStatus() != 0) {
            throw new BizException(400, "只有待服务的预约可以改约");
        }
        if (isWithin2Hours(a)) {
            throw new BizException(400, "距开始不足 2 小时，请致电前台改约");
        }
        Schedule slot = scheduleService.occupy(newScheduleId);
        scheduleService.release(a.getScheduleId());

        Appointment upd = new Appointment();
        upd.setId(id);
        upd.setScheduleId(newScheduleId);
        upd.setAppointDate(slot.getWorkDate());
        appointMapper.updateById(upd);
    }

    /** 爽约标记（前台超时未到手动处理） */
    @Transactional
    public void markAbsent(Long id) {
        Appointment a = mustGet(id);
        if (a.getStatus() != 0) {
            throw new BizException(400, "只有待服务的预约可以标记爽约");
        }
        if (a.getCardId() != null) {
            deductOnce(a.getCardId());
        }
        Appointment upd = new Appointment();
        upd.setId(id);
        upd.setStatus(3);
        appointMapper.updateById(upd);
        scheduleService.release(a.getScheduleId());
    }

    /** 核销前预览：展示卡余额与本次扣次，不做任何写操作 */
    public Map<String, Object> preview(String appointNo) {
        Appointment a = appointMapper.selectOne(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getAppointNo, appointNo).last("limit 1"));
        if (a == null) {
            throw new BizException(404, "预约号不存在，请核对后重试");
        }
        fill(List.of(a));
        Map<String, Object> out = new HashMap<>();
        out.put("appointment", a);
        out.put("canCheckin", a.getStatus() == 0);
        out.put("message", a.getStatus() == 0 ? "可核销" : statusText(a.getStatus()) + "，不可核销");
        if (a.getCardId() != null) {
            CourseCard card = cardMapper.selectById(a.getCardId());
            if (card != null) {
                out.put("card", card);
                out.put("remainTimes", card.getTotalTimes() - card.getUsedTimes());
                out.put("expired", card.getExpireDate() != null
                        && card.getExpireDate().isBefore(LocalDate.now()));
            }
        }
        return out;
    }

    /**
     * 到店核销：扣次 + 写服务记录 + 预约置完成。
     * 同一预约只能核销一次（appointment.status 前置校验 + service_record 唯一键兜底）。
     */
    @Transactional
    public Map<String, Object> checkin(String appointNo, String content) {
        Appointment a = appointMapper.selectOne(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getAppointNo, appointNo).last("limit 1"));
        if (a == null) {
            throw new BizException(404, "预约号不存在，请核对后重试");
        }
        if (a.getStatus() != 0) {
            throw new BizException(409, "该预约当前为「" + statusText(a.getStatus()) + "」，不能重复核销");
        }
        Long exists = recordMapper.selectCount(Wrappers.<ServiceRecord>lambdaQuery()
                .eq(ServiceRecord::getAppointmentId, a.getId()));
        if (exists != null && exists > 0) {
            throw new BizException(409, "该预约已生成服务记录，不能重复核销");
        }

        int remain = 0;
        if (a.getCardId() != null) {
            remain = deductOnce(a.getCardId());
        }

        ServiceRecord r = new ServiceRecord();
        r.setAppointmentId(a.getId());
        r.setCardId(a.getCardId());
        r.setTherapistId(a.getTherapistId());
        r.setServiceTime(LocalDateTime.now());
        r.setContent(content);
        recordMapper.insert(r);

        Appointment upd = new Appointment();
        upd.setId(a.getId());
        upd.setStatus(1);
        appointMapper.updateById(upd);

        Map<String, Object> out = new HashMap<>();
        out.put("appointNo", a.getAppointNo());
        out.put("recordId", r.getId());
        out.put("remainTimes", remain);
        out.put("message", a.getCardId() == null ? "已核销（单次支付）" : "已核销，卡内剩余 " + remain + " 次");
        return out;
    }

    /** 扣一次：卡必须有效、未过期、有余次；用满自动置「已用完」 */
    private int deductOnce(Long cardId) {
        CourseCard card = cardMapper.selectById(cardId);
        if (card == null) {
            throw new BizException(400, "疗程卡不存在");
        }
        if (card.getStatus() != null && card.getStatus() == 3) {
            throw new BizException(400, "该卡已过期，不可核销，可申请延期一次");
        }
        if (card.getStatus() != null && card.getStatus() == 2) {
            throw new BizException(400, "该卡次数已用完，请续卡");
        }
        if (card.getExpireDate() != null && card.getExpireDate().isBefore(LocalDate.now())) {
            throw new BizException(400, "该卡已过期，不可核销");
        }
        int used = card.getUsedTimes() == null ? 0 : card.getUsedTimes();
        if (used >= card.getTotalTimes()) {
            throw new BizException(400, "该卡次数已用完");
        }
        CourseCard upd = new CourseCard();
        upd.setId(cardId);
        upd.setUsedTimes(used + 1);
        if (used + 1 >= card.getTotalTimes()) {
            upd.setStatus(2);
        }
        cardMapper.updateById(upd);
        return card.getTotalTimes() - used - 1;
    }

    private void checkCardUsable(CourseCard card, Long itemId) {
        if (card == null) {
            throw new BizException(400, "疗程卡不存在");
        }
        if (card.getCustomerId() != null && !Objects.equals(card.getCustomerId(), UserContext.userId())
                && !"reception".equals(UserContext.roleCode()) && !"manager".equals(UserContext.roleCode())) {
            throw new BizException(403, "只能使用本人的疗程卡");
        }
        if (!Objects.equals(card.getItemId(), itemId)) {
            throw new BizException(400, "该卡不适用于所选项目");
        }
        if (card.getStatus() != null && card.getStatus() != 1) {
            throw new BizException(400, "该卡当前不可用（状态：" + cardStatusText(card.getStatus()) + "）");
        }
        if (card.getExpireDate() != null && card.getExpireDate().isBefore(LocalDate.now())) {
            throw new BizException(400, "该卡已过期");
        }
        int used = card.getUsedTimes() == null ? 0 : card.getUsedTimes();
        if (used >= card.getTotalTimes()) {
            throw new BizException(400, "该卡次数已用完");
        }
    }

    private boolean isWithin2Hours(Appointment a) {
        if (a.getAppointDate() == null || a.getScheduleId() == null) {
            return false;
        }
        Schedule s = scheduleMapper.selectById(a.getScheduleId());
        if (s == null) {
            return false;
        }
        LocalDateTime start = LocalDateTime.of(a.getAppointDate(), s.getStartTime());
        return LocalDateTime.now().isAfter(start.minusHours(2));
    }

    /** 代客预约用：顾客下拉（按姓名/手机号模糊） */
    public List<Map<String, Object>> customerOptions(String keyword) {
        List<SysUser> list = userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getRoleCode, "customer")
                .eq(SysUser::getStatus, 1)
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(SysUser::getRealName, keyword)
                        .or().like(SysUser::getPhone, keyword))
                .last("limit 30"));
        List<Map<String, Object>> out = new java.util.ArrayList<>();
        for (SysUser u : list) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("name", u.getRealName() == null ? u.getUsername() : u.getRealName());
            m.put("phone", u.getPhone());
            out.add(m);
        }
        return out;
    }

    private Appointment mustGet(Long id) {
        Appointment a = appointMapper.selectById(id);
        if (a == null) {
            throw new BizException(404, "预约单不存在");
        }
        return a;
    }

    /** 列表补全顾客、技师、项目、卡号与时段文本，避免前端多次请求 */
    private void fill(List<Appointment> list) {
        if (list.isEmpty()) {
            return;
        }
        List<Long> userIds = list.stream().map(Appointment::getCustomerId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<Long> tIds = list.stream().map(Appointment::getTherapistId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<Long> iIds = list.stream().map(Appointment::getItemId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        List<Long> sIds = list.stream().map(Appointment::getScheduleId).filter(Objects::nonNull).distinct().collect(Collectors.toList());

        Map<Long, SysUser> users = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(SysUser::getId, u -> u));
        Map<Long, Therapist> ts = tIds.isEmpty() ? Map.of()
                : therapistMapper.selectBatchIds(tIds).stream().collect(Collectors.toMap(Therapist::getId, t -> t));
        Map<Long, TherapyItem> items = iIds.isEmpty() ? Map.of()
                : itemMapper.selectBatchIds(iIds).stream().collect(Collectors.toMap(TherapyItem::getId, i -> i));
        Map<Long, Schedule> slots = sIds.isEmpty() ? Map.of()
                : scheduleMapper.selectBatchIds(sIds).stream().collect(Collectors.toMap(Schedule::getId, s -> s));

        for (Appointment a : list) {
            SysUser u = users.get(a.getCustomerId());
            if (u != null) {
                a.setCustomerName(u.getRealName() == null ? u.getUsername() : u.getRealName());
                a.setCustomerPhone(u.getPhone());
            }
            Therapist t = ts.get(a.getTherapistId());
            a.setTherapistName(t == null ? "—" : t.getName());
            TherapyItem i = items.get(a.getItemId());
            a.setItemName(i == null ? "—" : i.getName());
            a.setItemDuration(i == null ? null : i.getDuration());
            Schedule s = slots.get(a.getScheduleId());
            if (s != null) {
                a.setSlotText(s.getStartTime().toString().substring(0, 5) + "-"
                        + s.getEndTime().toString().substring(0, 5));
            }
            if (a.getCardId() != null) {
                CourseCard c = cardMapper.selectById(a.getCardId());
                a.setCardNo(c == null ? null : c.getCardNo());
            }
        }
    }

    public static String statusText(Integer s) {
        if (s == null) {
            return "未知";
        }
        return switch (s) {
            case 0 -> "待服务";
            case 1 -> "已完成";
            case 2 -> "已取消";
            case 3 -> "已爽约";
            default -> "未知";
        };
    }

    public static String cardStatusText(Integer s) {
        if (s == null) {
            return "未知";
        }
        return switch (s) {
            case 1 -> "有效";
            case 2 -> "已用完";
            case 3 -> "已过期";
            case 4 -> "已退卡";
            case 5 -> "退卡审批中";
            default -> "未知";
        };
    }

    private Long toLong(Object o) {
        if (o == null || String.valueOf(o).isBlank() || "null".equals(String.valueOf(o))) {
            return null;
        }
        return Long.valueOf(String.valueOf(o));
    }
}
