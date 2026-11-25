package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gym.fit.common.BizException;
import com.gym.fit.common.PageResult;
import com.gym.fit.common.UserContext;
import com.gym.fit.entity.CoachSchedule;
import com.gym.fit.entity.SysUser;
import com.gym.fit.mapper.CoachScheduleMapper;
import com.gym.fit.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * 教练档期：按周排班，会员只能约空闲时段（需求文档 3.2 约课）。
 * 同一教练同一时段容量 1，约满即置为「已满」，booking 侧还会再校验一次冲突。
 */
@Service
public class ScheduleService {

    @Autowired private CoachScheduleMapper scheduleMapper;
    @Autowired private SysUserMapper userMapper;

    public PageResult<Map<String, Object>> page(long page, long size, Long coachId, String startDate, String endDate) {
        LambdaQueryWrapper<CoachSchedule> q = new LambdaQueryWrapper<>();
        if (coachId != null) q.eq(CoachSchedule::getCoachId, coachId);
        if (startDate != null && !startDate.isEmpty()) q.ge(CoachSchedule::getWorkDate, startDate);
        if (endDate != null && !endDate.isEmpty()) q.le(CoachSchedule::getWorkDate, endDate);
        q.orderByAsc(CoachSchedule::getWorkDate).orderByAsc(CoachSchedule::getStartTime);
        Page<CoachSchedule> p = scheduleMapper.selectPage(new Page<>(page, size), q);
        Map<Long, String> coachNames = coachMap();
        List<Map<String, Object>> records = new ArrayList<>();
        for (CoachSchedule s : p.getRecords()) records.add(mapOf(s, coachNames));
        return PageResult.of(records, p.getTotal(), page, size);
    }

    /** 某教练某周的档期，门户选时段用 */
    public List<Map<String, Object>> week(Long coachId, String startDate, int days) {
        LocalDate from = startDate == null || startDate.isEmpty() ? LocalDate.now() : LocalDate.parse(startDate);
        List<CoachSchedule> list = scheduleMapper.selectList(new LambdaQueryWrapper<CoachSchedule>()
                .eq(CoachSchedule::getCoachId, coachId)
                .ge(CoachSchedule::getWorkDate, from)
                .lt(CoachSchedule::getWorkDate, from.plusDays(days))
                .orderByAsc(CoachSchedule::getWorkDate).orderByAsc(CoachSchedule::getStartTime));
        Map<Long, String> coachNames = coachMap();
        List<Map<String, Object>> out = new ArrayList<>();
        for (CoachSchedule s : list) out.add(mapOf(s, coachNames));
        return out;
    }

    /** 可约时段：未来 7 天，排除已满、停课与已过去的时间 */
    public List<Map<String, Object>> available(Long coachId) {
        LocalDate today = LocalDate.now();
        List<CoachSchedule> list = scheduleMapper.selectList(new LambdaQueryWrapper<CoachSchedule>()
                .eq(CoachSchedule::getCoachId, coachId)
                .ge(CoachSchedule::getWorkDate, today)
                .lt(CoachSchedule::getWorkDate, today.plusDays(8))
                .ne(CoachSchedule::getStatus, 3)
                .orderByAsc(CoachSchedule::getWorkDate).orderByAsc(CoachSchedule::getStartTime));
        List<Map<String, Object>> out = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (CoachSchedule s : list) {
            LocalDateTime start = LocalDateTime.of(s.getWorkDate(), LocalTime.parse(s.getStartTime()));
            if (!start.isAfter(now)) continue;
            if (s.getBooked() >= s.getCapacity()) continue;
            Map<String, Object> m = mapOf(s, coachMap());
            m.put("classTime", start);
            out.add(m);
        }
        return out;
    }

    /** 批量排班：某教练从 startDate 起连续 days 天，每天 slots 个时段 */
    @Transactional
    public int batch(Long coachId, String startDate, int days, List<String> slots) {
        if (coachId == null) coachId = UserContext.id();
        if (slots == null || slots.isEmpty()) slots = Arrays.asList("09:00-10:00", "14:00-15:00", "19:00-20:00");
        LocalDate from = startDate == null || startDate.isEmpty() ? LocalDate.now() : LocalDate.parse(startDate);
        int created = 0;
        for (int d = 0; d < Math.max(1, days); d++) {
            LocalDate date = from.plusDays(d);
            for (String slot : slots) {
                String[] parts = slot.split("-");
                if (parts.length != 2) continue;
                Long exists = scheduleMapper.selectCount(new LambdaQueryWrapper<CoachSchedule>()
                        .eq(CoachSchedule::getCoachId, coachId)
                        .eq(CoachSchedule::getWorkDate, date)
                        .eq(CoachSchedule::getStartTime, parts[0]));
                if (exists != null && exists > 0) continue;
                CoachSchedule s = new CoachSchedule();
                s.setCoachId(coachId);
                s.setWorkDate(date);
                s.setStartTime(parts[0]);
                s.setEndTime(parts[1]);
                s.setCapacity(1);
                s.setBooked(0);
                s.setStatus(1);
                s.setCreateTime(LocalDateTime.now());
                s.setUpdateTime(LocalDateTime.now());
                scheduleMapper.insert(s);
                created++;
            }
        }
        return created;
    }

    @Transactional
    public CoachSchedule save(CoachSchedule s) {
        if (s.getId() == null) {
            if (s.getStartTime() == null || s.getEndTime() == null) throw new BizException(400, "请填写时段");
            Long exists = scheduleMapper.selectCount(new LambdaQueryWrapper<CoachSchedule>()
                    .eq(CoachSchedule::getCoachId, s.getCoachId())
                    .eq(CoachSchedule::getWorkDate, s.getWorkDate())
                    .eq(CoachSchedule::getStartTime, s.getStartTime()));
            if (exists != null && exists > 0) throw new BizException(400, "该时段已存在");
            if (s.getCapacity() == null) s.setCapacity(1);
            if (s.getBooked() == null) s.setBooked(0);
            if (s.getStatus() == null) s.setStatus(1);
            s.setCreateTime(LocalDateTime.now());
            s.setUpdateTime(LocalDateTime.now());
            scheduleMapper.insert(s);
        } else {
            s.setUpdateTime(LocalDateTime.now());
            scheduleMapper.updateById(s);
        }
        return s;
    }

    public void remove(Long id) {
        CoachSchedule s = scheduleMapper.selectById(id);
        if (s == null) return;
        if (s.getBooked() != null && s.getBooked() > 0) throw new BizException(400, "该时段已有约课，不能删除");
        scheduleMapper.deleteById(id);
    }

    /** 约课时占用时段；已满返回 false */
    @Transactional
    public boolean occupy(Long coachId, LocalDateTime classTime) {
        CoachSchedule s = scheduleMapper.selectOne(new LambdaQueryWrapper<CoachSchedule>()
                .eq(CoachSchedule::getCoachId, coachId)
                .eq(CoachSchedule::getWorkDate, classTime.toLocalDate())
                .eq(CoachSchedule::getStartTime, String.format("%02d:%02d", classTime.getHour(), classTime.getMinute()))
                .last("limit 1"));
        if (s == null) return false;
        if (s.getStatus() != null && s.getStatus() == 3) return false;
        if (s.getBooked() >= s.getCapacity()) return false;
        s.setBooked(s.getBooked() + 1);
        if (s.getBooked() >= s.getCapacity()) s.setStatus(2);
        s.setUpdateTime(LocalDateTime.now());
        scheduleMapper.updateById(s);
        return true;
    }

    /** 取消/退课时释放时段 */
    @Transactional
    public void release(Long coachId, LocalDateTime classTime) {
        CoachSchedule s = scheduleMapper.selectOne(new LambdaQueryWrapper<CoachSchedule>()
                .eq(CoachSchedule::getCoachId, coachId)
                .eq(CoachSchedule::getWorkDate, classTime.toLocalDate())
                .eq(CoachSchedule::getStartTime, String.format("%02d:%02d", classTime.getHour(), classTime.getMinute()))
                .last("limit 1"));
        if (s == null) return;
        s.setBooked(Math.max(0, s.getBooked() - 1));
        if (s.getStatus() != null && s.getStatus() == 2) s.setStatus(1);
        s.setUpdateTime(LocalDateTime.now());
        scheduleMapper.updateById(s);
    }

    public Map<Long, String> coachMap() {
        Map<Long, String> map = new LinkedHashMap<>();
        for (SysUser u : userMapper.selectList(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRoleCode, "coach"))) {
            map.put(u.getId(), u.getRealName());
        }
        return map;
    }

    private Map<String, Object> mapOf(CoachSchedule s, Map<Long, String> coachNames) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("coachId", s.getCoachId());
        m.put("coachName", coachNames.getOrDefault(s.getCoachId(), "-"));
        m.put("workDate", s.getWorkDate());
        m.put("startTime", s.getStartTime());
        m.put("endTime", s.getEndTime());
        m.put("capacity", s.getCapacity());
        m.put("booked", s.getBooked());
        m.put("status", s.getStatus());
        m.put("remark", s.getRemark());
        m.put("weekday", weekday(s.getWorkDate()));
        return m;
    }

    private String weekday(LocalDate d) {
        if (d == null) return "";
        String[] w = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
        return w[d.getDayOfWeek().getValue() - 1];
    }
}
