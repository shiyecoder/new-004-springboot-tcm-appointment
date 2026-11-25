package com.tcm.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tcm.common.BizException;
import com.tcm.entity.Schedule;
import com.tcm.mapper.ScheduleMapper;
import com.tcm.mapper.TherapistMapper;
import com.tcm.entity.Therapist;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 技师排班（半小时以上粒度）。
 *
 * 状态机：0 可约 → 1 已约（下单占用）→ 0 可约（取消/改约释放）；
 * 3 停用表示技师临时不可约，不影响已有预约。
 */
@Service
public class ScheduleService {

    private final ScheduleMapper scheduleMapper;
    private final TherapistMapper therapistMapper;

    public ScheduleService(ScheduleMapper scheduleMapper, TherapistMapper therapistMapper) {
        this.scheduleMapper = scheduleMapper;
        this.therapistMapper = therapistMapper;
    }

    /** 某技师某天的时段（顾客端选时段用） */
    public List<Schedule> slots(Long therapistId, LocalDate date) {
        return scheduleMapper.selectList(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getTherapistId, therapistId)
                .eq(Schedule::getWorkDate, date)
                .orderByAsc(Schedule::getStartTime));
    }

    /** 排班维护页：一周视图，按日期分组 */
    public Map<String, Object> week(Long therapistId, LocalDate startDate) {
        LocalDate from = startDate == null ? LocalDate.now() : startDate;
        LocalDate to = from.plusDays(6);
        List<Schedule> list = scheduleMapper.selectList(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getTherapistId, therapistId)
                .between(Schedule::getWorkDate, from, to)
                .orderByAsc(Schedule::getWorkDate)
                .orderByAsc(Schedule::getStartTime));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("startDate", from.toString());
        out.put("endDate", to.toString());
        // 前端按「时段行 × 日期列」渲染，这里给出按日期分组的列表
        Map<String, List<Schedule>> byDate = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            byDate.put(from.plusDays(i).toString(), new ArrayList<>());
        }
        for (Schedule s : list) {
            byDate.computeIfAbsent(s.getWorkDate().toString(), k -> new ArrayList<>()).add(s);
        }
        out.put("days", byDate);

        Therapist t = therapistMapper.selectById(therapistId);
        out.put("therapistName", t == null ? "" : t.getName());
        long bookable = list.stream().filter(s -> s.getStatus() != null && s.getStatus() == 0).count();
        long booked = list.stream().filter(s -> s.getStatus() != null && s.getStatus() == 1).count();
        out.put("bookableCount", bookable);
        out.put("bookedCount", booked);
        return out;
    }

    /**
     * 按周批量设置可约时段。
     * 同一技师同一天同一开始时间已存在则跳过（幂等），避免重复插入。
     */
    @Transactional
    public int batch(Long therapistId, LocalDate startDate, int days, List<String> slotTexts) {
        if (therapistId == null) {
            throw new BizException(400, "请选择技师");
        }
        if (slotTexts == null || slotTexts.isEmpty()) {
            throw new BizException(400, "请至少选择一个时段");
        }
        LocalDate from = startDate == null ? LocalDate.now() : startDate;
        int created = 0;
        for (int d = 0; d < Math.min(days, 14); d++) {
            LocalDate date = from.plusDays(d);
            for (String text : slotTexts) {
                String[] arr = text.split("-");
                if (arr.length != 2) {
                    continue;
                }
                LocalTime begin = LocalTime.parse(arr[0].trim());
                LocalTime end = LocalTime.parse(arr[1].trim());
                Long exists = scheduleMapper.selectCount(Wrappers.<Schedule>lambdaQuery()
                        .eq(Schedule::getTherapistId, therapistId)
                        .eq(Schedule::getWorkDate, date)
                        .eq(Schedule::getStartTime, begin));
                if (exists != null && exists > 0) {
                    continue;
                }
                Schedule s = new Schedule();
                s.setTherapistId(therapistId);
                s.setWorkDate(date);
                s.setStartTime(begin);
                s.setEndTime(end);
                s.setStatus(0);
                scheduleMapper.insert(s);
                created++;
            }
        }
        return created;
    }

    /** 临时停用 / 恢复：已约时段不允许停用，需先处理预约 */
    @Transactional
    public void changeStatus(Long id, Integer status) {
        Schedule s = scheduleMapper.selectById(id);
        if (s == null) {
            throw new BizException(404, "时段不存在");
        }
        if (status == 3 && s.getStatus() != null && s.getStatus() == 1) {
            throw new BizException(400, "该时段已被预约，请先改约或取消");
        }
        Schedule upd = new Schedule();
        upd.setId(id);
        upd.setStatus(status);
        scheduleMapper.updateById(upd);
    }

    /** 取消/改约时释放时段 */
    @Transactional
    public void release(Long scheduleId) {
        if (scheduleId == null) {
            return;
        }
        Schedule upd = new Schedule();
        upd.setId(scheduleId);
        upd.setStatus(0);
        scheduleMapper.updateById(upd);
    }

    /** 占用时段；已被占用则抛错，保证「同一技师同一时段只能有一个有效预约」 */
    @Transactional
    public Schedule occupy(Long scheduleId) {
        Schedule s = scheduleMapper.selectById(scheduleId);
        if (s == null) {
            throw new BizException(400, "所选时段不存在");
        }
        if (s.getStatus() == null || s.getStatus() != 0) {
            throw new BizException(409, "该时段已被预约，请换个时间");
        }
        Schedule upd = new Schedule();
        upd.setId(scheduleId);
        upd.setStatus(1);
        scheduleMapper.updateById(upd);
        return s;
    }
}
