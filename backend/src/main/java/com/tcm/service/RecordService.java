package com.tcm.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tcm.common.BizException;
import com.tcm.common.PageResult;
import com.tcm.common.UserContext;
import com.tcm.entity.Appointment;
import com.tcm.entity.ServiceRecord;
import com.tcm.entity.SysUser;
import com.tcm.entity.Therapist;
import com.tcm.entity.TherapyItem;
import com.tcm.mapper.AppointmentMapper;
import com.tcm.mapper.ServiceRecordMapper;
import com.tcm.mapper.SysUserMapper;
import com.tcm.mapper.TherapistMapper;
import com.tcm.mapper.TherapyItemMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 服务记录：核销即生成，顾客评价后计入技师星级。
 */
@Service
public class RecordService {

    private final ServiceRecordMapper recordMapper;
    private final AppointmentMapper appointMapper;
    private final SysUserMapper userMapper;
    private final TherapistMapper therapistMapper;
    private final TherapyItemMapper itemMapper;

    public RecordService(ServiceRecordMapper recordMapper, AppointmentMapper appointMapper,
                         SysUserMapper userMapper, TherapistMapper therapistMapper,
                         TherapyItemMapper itemMapper) {
        this.recordMapper = recordMapper;
        this.appointMapper = appointMapper;
        this.userMapper = userMapper;
        this.therapistMapper = therapistMapper;
        this.itemMapper = itemMapper;
    }

    public PageResult<ServiceRecord> page(int page, int size, Long therapistId, Integer star, LocalDate date) {
        Page<ServiceRecord> p = recordMapper.selectPage(new Page<>(page, Math.min(size, 100)),
                Wrappers.<ServiceRecord>lambdaQuery()
                        .eq(therapistId != null, ServiceRecord::getTherapistId, therapistId)
                        .eq(star != null, ServiceRecord::getStar, star)
                        .ge(date != null, ServiceRecord::getServiceTime,
                                date == null ? null : date.atStartOfDay())
                        .lt(date != null, ServiceRecord::getServiceTime,
                                date == null ? null : date.plusDays(1).atStartOfDay())
                        .orderByDesc(ServiceRecord::getServiceTime));
        fill(p.getRecords());
        return PageResult.of(p);
    }

    /** 顾客端：我的服务记录（可对未评价的记录打分） */
    public List<ServiceRecord> my() {
        List<Appointment> mine = appointMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getCustomerId, UserContext.userId()));
        if (mine.isEmpty()) {
            return List.of();
        }
        List<Long> ids = mine.stream().map(Appointment::getId).collect(Collectors.toList());
        List<ServiceRecord> list = recordMapper.selectList(Wrappers.<ServiceRecord>lambdaQuery()
                .in(ServiceRecord::getAppointmentId, ids)
                .orderByDesc(ServiceRecord::getServiceTime));
        fill(list);
        return list;
    }

    /**
     * 评价服务：写入评分与评价文本，并按该技师全部评分重算星级。
     */
    @Transactional
    public Map<String, Object> comment(Long recordId, Integer star, String comment) {
        if (star == null || star < 1 || star > 5) {
            throw new BizException(400, "评分需在 1-5 之间");
        }
        ServiceRecord r = recordMapper.selectById(recordId);
        if (r == null) {
            throw new BizException(404, "服务记录不存在");
        }
        if (r.getStar() != null) {
            throw new BizException(400, "该服务已评价过，不能重复评价");
        }
        ServiceRecord upd = new ServiceRecord();
        upd.setId(recordId);
        upd.setStar(star);
        upd.setComment(comment);
        recordMapper.updateById(upd);

        // 重算星级（保留两位小数）
        List<ServiceRecord> all = recordMapper.selectList(Wrappers.<ServiceRecord>lambdaQuery()
                .eq(ServiceRecord::getTherapistId, r.getTherapistId())
                .isNotNull(ServiceRecord::getStar));
        BigDecimal avg = BigDecimal.valueOf(all.stream().mapToInt(ServiceRecord::getStar).average().orElse(5.0))
                .setScale(2, RoundingMode.HALF_UP);
        Therapist t = new Therapist();
        t.setId(r.getTherapistId());
        t.setStar(avg);
        therapistMapper.updateById(t);

        return Map.of("therapistStar", avg, "message", "评价成功，技师星级已更新");
    }

    private void fill(List<ServiceRecord> list) {
        if (list.isEmpty()) {
            return;
        }
        List<Long> aids = list.stream().map(ServiceRecord::getAppointmentId).distinct().collect(Collectors.toList());
        Map<Long, Appointment> apps = appointMapper.selectBatchIds(aids).stream()
                .collect(Collectors.toMap(Appointment::getId, a -> a));
        List<Long> tids = list.stream().map(ServiceRecord::getTherapistId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, Therapist> ts = tids.isEmpty() ? Map.of()
                : therapistMapper.selectBatchIds(tids).stream().collect(Collectors.toMap(Therapist::getId, t -> t));
        List<Long> iids = apps.values().stream().map(Appointment::getItemId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, TherapyItem> items = iids.isEmpty() ? Map.of()
                : itemMapper.selectBatchIds(iids).stream().collect(Collectors.toMap(TherapyItem::getId, i -> i));
        List<Long> cids = apps.values().stream().map(Appointment::getCustomerId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, SysUser> users = cids.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(cids).stream().collect(Collectors.toMap(SysUser::getId, u -> u));

        for (ServiceRecord r : list) {
            Appointment a = apps.get(r.getAppointmentId());
            if (a != null) {
                r.setAppointNo(a.getAppointNo());
                TherapyItem i = items.get(a.getItemId());
                r.setItemName(i == null ? "—" : i.getName());
                SysUser u = users.get(a.getCustomerId());
                r.setCustomerName(u == null ? "—" : (u.getRealName() == null ? u.getUsername() : u.getRealName()));
            }
            Therapist t = ts.get(r.getTherapistId());
            r.setTherapistName(t == null ? "—" : t.getName());
            if (r.getServiceTime() != null) {
                r.setCommentTime(r.getServiceTime().toString().replace("T", " "));
            }
        }
    }
}
