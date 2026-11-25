package com.tcm.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 经营统计：看板 KPI、技师上座率、项目销量、卡到期提醒。
 *
 * 数据量在演示规模内（百级），这里用内存聚合，避免为几张报表写 XML；
 * 真实上万级数据应下推到 SQL 分组。
 */
@Service
public class StatService {

    private final AppointmentMapper appointMapper;
    private final CourseCardMapper cardMapper;
    private final ServiceRecordMapper recordMapper;
    private final ScheduleMapper scheduleMapper;
    private final TherapistMapper therapistMapper;
    private final TherapyItemMapper itemMapper;
    private final SysUserMapper userMapper;

    public StatService(AppointmentMapper appointMapper, CourseCardMapper cardMapper,
                       ServiceRecordMapper recordMapper, ScheduleMapper scheduleMapper,
                       TherapistMapper therapistMapper, TherapyItemMapper itemMapper,
                       SysUserMapper userMapper) {
        this.appointMapper = appointMapper;
        this.cardMapper = cardMapper;
        this.recordMapper = recordMapper;
        this.scheduleMapper = scheduleMapper;
        this.therapistMapper = therapistMapper;
        this.itemMapper = itemMapper;
        this.userMapper = userMapper;
    }

    public Map<String, Object> dashboard() {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        List<TherapyItem> items = itemMapper.selectList(Wrappers.emptyWrapper());
        Map<Long, TherapyItem> itemMap = items.stream().collect(Collectors.toMap(TherapyItem::getId, i -> i));
        List<Appointment> monthAppoints = appointMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .ge(Appointment::getAppointDate, monthStart));
        List<CourseCard> cards = cardMapper.selectList(Wrappers.emptyWrapper());

        // 本月营收 = 本月新售卡金额 + 本月单次支付核销的项目价
        BigDecimal cardRevenue = cards.stream()
                .filter(c -> c.getCreateTime() != null && !c.getCreateTime().toLocalDate().isBefore(monthStart))
                .map(CourseCard::getAmount).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        LocalDate from = monthStart;
        List<ServiceRecord> monthRecords = recordMapper.selectList(Wrappers.<ServiceRecord>lambdaQuery()
                .ge(ServiceRecord::getServiceTime, from.atStartOfDay()));
        BigDecimal singleRevenue = BigDecimal.ZERO;
        for (ServiceRecord r : monthRecords) {
            if (r.getCardId() == null) {
                Appointment a = appointMapper.selectById(r.getAppointmentId());
                TherapyItem i = a == null ? null : itemMap.get(a.getItemId());
                if (i != null && i.getPrice() != null) {
                    singleRevenue = singleRevenue.add(i.getPrice());
                }
            }
        }
        BigDecimal monthRevenue = cardRevenue.add(singleRevenue);

        long activeCards = cards.stream().filter(c -> c.getStatus() != null && c.getStatus() == 1).count();
        long expiring = cards.stream().filter(c -> c.getStatus() != null && c.getStatus() == 1
                && c.getExpireDate() != null
                && !c.getExpireDate().isBefore(today)
                && ChronoUnit.DAYS.between(today, c.getExpireDate()) <= 30).count();
        long pendingRefund = cards.stream().filter(c -> c.getStatus() != null && c.getStatus() == 5).count();
        List<Therapist> therapists = therapistMapper.selectList(Wrappers.<Therapist>lambdaQuery()
                .eq(Therapist::getStatus, 1));
        double avgStar = therapists.stream().filter(t -> t.getStar() != null)
                .mapToDouble(t -> t.getStar().doubleValue()).average().orElse(0);

        long todayPending = appointMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getAppointDate, today).eq(Appointment::getStatus, 0));
        long yesterdayAbsent = appointMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getAppointDate, today.minusDays(1)).eq(Appointment::getStatus, 3));

        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("monthRevenue", monthRevenue.setScale(2, RoundingMode.HALF_UP));
        kpi.put("monthAppointments", monthAppoints.size());
        kpi.put("activeCards", activeCards);
        kpi.put("avgStar", BigDecimal.valueOf(avgStar).setScale(2, RoundingMode.HALF_UP));
        kpi.put("expiring30", expiring);
        kpi.put("therapistCount", therapists.size());

        // ---- 近 7 日：营收（核销项目价）与核销次数 ----
        List<String> dates = new ArrayList<>();
        List<BigDecimal> revenue7 = new ArrayList<>();
        List<Long> checkin7 = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            dates.add(d.toString().substring(5));
            List<ServiceRecord> dayRecords = recordMapper.selectList(Wrappers.<ServiceRecord>lambdaQuery()
                    .ge(ServiceRecord::getServiceTime, d.atStartOfDay())
                    .lt(ServiceRecord::getServiceTime, d.plusDays(1).atStartOfDay()));
            checkin7.add((long) dayRecords.size());
            BigDecimal sum = BigDecimal.ZERO;
            for (ServiceRecord r : dayRecords) {
                Appointment a = appointMapper.selectById(r.getAppointmentId());
                TherapyItem it = a == null ? null : itemMap.get(a.getItemId());
                if (it != null && it.getPrice() != null) {
                    sum = sum.add(it.getPrice());
                }
            }
            revenue7.add(sum);
        }

        // ---- 项目分类占比（本月核销次数） ----
        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (ServiceRecord r : monthRecords) {
            Appointment a = appointMapper.selectById(r.getAppointmentId());
            TherapyItem it = a == null ? null : itemMap.get(a.getItemId());
            String cat = it == null ? "其他" : it.getCategory();
            byCategory.merge(cat, 1L, Long::sum);
        }
        List<Map<String, Object>> categories = new ArrayList<>();
        long totalCat = byCategory.values().stream().mapToLong(Long::longValue).sum();
        byCategory.forEach((k, v) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", k);
            m.put("value", v);
            m.put("percent", totalCat == 0 ? 0 : Math.round(v * 100.0 / totalCat));
            categories.add(m);
        });

        // ---- 技师上座率（本周 已约/可约） ----
        List<Map<String, Object>> occupancy = new ArrayList<>();
        for (Therapist t : therapists) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", t.getName());
            m.put("rate", weekOccupancy(t.getId()));
            occupancy.add(m);
        }
        occupancy.sort((a, b) -> Long.compare((Long) b.get("rate"), (Long) a.get("rate")));

        // ---- 今日时段占用 ----
        List<Map<String, Object>> todaySlots = new ArrayList<>();
        for (Therapist t : therapists) {
            List<Schedule> slots = scheduleMapper.selectList(Wrappers.<Schedule>lambdaQuery()
                    .eq(Schedule::getTherapistId, t.getId())
                    .eq(Schedule::getWorkDate, today)
                    .orderByAsc(Schedule::getStartTime)
                    .last("limit 3"));
            for (Schedule s : slots) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("time", s.getStartTime().toString().substring(0, 5));
                m.put("status", s.getStatus());
                m.put("therapist", t.getName());
                todaySlots.add(m);
            }
            if (todaySlots.size() >= 8) {
                break;
            }
        }

        // ---- 近 6 个月核销营收（看板第 4 图：月度趋势） ----
        List<Map<String, Object>> monthly = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            LocalDate m0 = today.withDayOfMonth(1).minusMonths(i);
            LocalDate m1 = m0.plusMonths(1);
            List<ServiceRecord> monthList = recordMapper.selectList(Wrappers.<ServiceRecord>lambdaQuery()
                    .ge(ServiceRecord::getServiceTime, m0.atStartOfDay())
                    .lt(ServiceRecord::getServiceTime, m1.atStartOfDay()));
            BigDecimal sum = BigDecimal.ZERO;
            for (ServiceRecord r : monthList) {
                Appointment a = appointMapper.selectById(r.getAppointmentId());
                TherapyItem it = a == null ? null : itemMap.get(a.getItemId());
                if (it != null && it.getPrice() != null) {
                    sum = sum.add(it.getPrice());
                }
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("month", m0.getMonthValue() + "月");
            m.put("revenue", sum.setScale(2, RoundingMode.HALF_UP));
            m.put("count", monthList.size());
            monthly.add(m);
        }

        // ---- 疗程卡状态分布（看板第 5 图：卡状态环形） ----
        String[] cardText = {"有效", "已用完", "已过期", "已退卡", "审批中"};
        List<Map<String, Object>> cardStats = new ArrayList<>();
        for (int st = 1; st <= 5; st++) {
            final int cur = st;
            long n = cards.stream().filter(c -> c.getStatus() != null && c.getStatus() == cur).count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", cardText[st - 1]);
            m.put("value", n);
            cardStats.add(m);
        }

        Map<String, Object> todos = new LinkedHashMap<>();
        todos.put("pendingRefund", pendingRefund);
        todos.put("expiringCards", expiring);
        todos.put("todayPending", todayPending);
        todos.put("yesterdayAbsent", yesterdayAbsent);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("kpi", kpi);
        out.put("dates", dates);
        out.put("revenue", revenue7);
        out.put("checkins", checkin7);
        out.put("categories", categories);
        out.put("occupancy", occupancy);
        out.put("todaySlots", todaySlots);
        out.put("monthly", monthly);
        out.put("cardStats", cardStats);
        out.put("todos", todos);
        return out;
    }

    /** 技师上座率：本周已约时段 / 全部可排时段（百分比整数） */
    public long weekOccupancy(Long therapistId) {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.minusDays(today.getDayOfWeek().getValue() - 1L);
        List<Schedule> week = scheduleMapper.selectList(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getTherapistId, therapistId)
                .between(Schedule::getWorkDate, monday, monday.plusDays(6))
                .ne(Schedule::getStatus, 3));
        if (week.isEmpty()) {
            return 0;
        }
        long booked = week.stream().filter(s -> s.getStatus() != null && s.getStatus() == 1).count();
        return Math.round(booked * 100.0 / week.size());
    }

    /** 上座率明细（按技师） */
    public List<Map<String, Object>> occupancy(Long therapistId) {
        List<Therapist> list = therapistId == null
                ? therapistMapper.selectList(Wrappers.<Therapist>lambdaQuery().eq(Therapist::getStatus, 1))
                : List.of(therapistMapper.selectById(therapistId));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Therapist t : list) {
            if (t == null) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("therapistId", t.getId());
            m.put("name", t.getName());
            m.put("rate", weekOccupancy(t.getId()));
            m.put("star", t.getStar());
            out.add(m);
        }
        return out;
    }

    /** 项目销量：本月核销次数与金额 */
    public List<Map<String, Object>> itemSales() {
        LocalDate monthStart = LocalDate.now().withDayOfMonth(1);
        List<ServiceRecord> records = recordMapper.selectList(Wrappers.<ServiceRecord>lambdaQuery()
                .ge(ServiceRecord::getServiceTime, monthStart.atStartOfDay()));
        Map<Long, TherapyItem> itemMap = itemMapper.selectList(Wrappers.emptyWrapper()).stream()
                .collect(Collectors.toMap(TherapyItem::getId, i -> i));
        Map<Long, long[]> counter = new LinkedHashMap<>();
        for (ServiceRecord r : records) {
            Appointment a = appointMapper.selectById(r.getAppointmentId());
            if (a == null) {
                continue;
            }
            counter.computeIfAbsent(a.getItemId(), k -> new long[1])[0]++;
        }
        List<Map<String, Object>> out = new ArrayList<>();
        counter.forEach((itemId, v) -> {
            TherapyItem it = itemMap.get(itemId);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("itemId", itemId);
            m.put("name", it == null ? "—" : it.getName());
            m.put("category", it == null ? "—" : it.getCategory());
            m.put("times", v[0]);
            m.put("amount", it == null || it.getPrice() == null ? BigDecimal.ZERO
                    : it.getPrice().multiply(BigDecimal.valueOf(v[0])).setScale(2, RoundingMode.HALF_UP));
            out.add(m);
        });
        out.sort((a, b) -> Long.compare((Long) b.get("times"), (Long) a.get("times")));
        return out;
    }

    /** 30 天内到期的有效卡，供批量推送续卡提醒 */
    public List<Map<String, Object>> expiring(int days) {
        LocalDate today = LocalDate.now();
        List<CourseCard> cards = cardMapper.selectList(Wrappers.<CourseCard>lambdaQuery()
                .eq(CourseCard::getStatus, 1)
                .isNotNull(CourseCard::getExpireDate)
                .le(CourseCard::getExpireDate, today.plusDays(days))
                .orderByAsc(CourseCard::getExpireDate));
        List<Long> uids = cards.stream().map(CourseCard::getCustomerId).distinct().collect(Collectors.toList());
        Map<Long, SysUser> users = uids.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(uids).stream().collect(Collectors.toMap(SysUser::getId, u -> u));
        Map<Long, TherapyItem> itemMap = itemMapper.selectList(Wrappers.emptyWrapper()).stream()
                .collect(Collectors.toMap(TherapyItem::getId, i -> i));
        List<Map<String, Object>> out = new ArrayList<>();
        for (CourseCard c : cards) {
            SysUser u = users.get(c.getCustomerId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("cardNo", c.getCardNo());
            m.put("customerName", u == null ? "—" : u.getRealName());
            m.put("phone", u == null ? "" : u.getPhone());
            m.put("itemName", itemMap.containsKey(c.getItemId()) ? itemMap.get(c.getItemId()).getName() : "—");
            m.put("remainTimes", c.getTotalTimes() - (c.getUsedTimes() == null ? 0 : c.getUsedTimes()));
            m.put("expireDate", c.getExpireDate());
            m.put("daysLeft", ChronoUnit.DAYS.between(today, c.getExpireDate()));
            out.add(m);
        }
        return out;
    }

    /** 顾客端首页统计（在岗技师、在售项目、平均评分） */
    public Map<String, Object> publicSummary() {
        long therapistCount = therapistMapper.selectCount(Wrappers.<Therapist>lambdaQuery().eq(Therapist::getStatus, 1));
        long itemCount = itemMapper.selectCount(Wrappers.<TherapyItem>lambdaQuery().eq(TherapyItem::getStatus, 1));
        List<Therapist> ts = therapistMapper.selectList(Wrappers.<Therapist>lambdaQuery().eq(Therapist::getStatus, 1));
        double avg = ts.stream().filter(t -> t.getStar() != null)
                .mapToDouble(t -> t.getStar().doubleValue()).average().orElse(0);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("therapistCount", therapistCount);
        m.put("itemCount", itemCount);
        m.put("avgStar", BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));
        m.put("now", LocalDateTime.now().toString().replace("T", " ").substring(0, 16));
        return m;
    }
}
