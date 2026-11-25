package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gym.fit.common.BizException;
import com.gym.fit.common.PageResult;
import com.gym.fit.common.UserContext;
import com.gym.fit.entity.*;
import com.gym.fit.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 约课与消课。三条硬规则（需求文档 3.4）：
 * 1) 课包过期或用完不可约课；
 * 2) 提前 4 小时以上取消不扣课，之后取消视为爽约扣 1 节；
 * 3) 同一教练同一时段只能约一名会员。
 */
@Service
public class BookingService {

    @Autowired private BookingMapper bookingMapper;
    @Autowired private CoursePackageMapper packageMapper;
    @Autowired private MemberMapper memberMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private ScheduleService scheduleService;
    @Autowired private MemberService memberService;

    @Value("${app.cancel-free-hours:4}")
    private int cancelFreeHours;

    /** 约课列表：店长看全量，教练看自己的，会员看自己的 */
    public PageResult<Map<String, Object>> page(long page, long size, Integer status, Long coachId,
                                                Long memberId, String startDate, String endDate, String keyword) {
        LambdaQueryWrapper<Booking> q = new LambdaQueryWrapper<>();
        String role = UserContext.role();
        if ("coach".equals(role)) {
            q.eq(Booking::getCoachId, UserContext.id());
        } else if ("member".equals(role)) {
            q.eq(Booking::getMemberId, myMemberId());
        }
        if (status != null) q.eq(Booking::getStatus, status);
        if (coachId != null) q.eq(Booking::getCoachId, coachId);
        if (memberId != null) q.eq(Booking::getMemberId, memberId);
        if (startDate != null && !startDate.isEmpty()) q.ge(Booking::getClassTime, startDate + " 00:00:00");
        if (endDate != null && !endDate.isEmpty()) q.le(Booking::getClassTime, endDate + " 23:59:59");
        if (keyword != null && !keyword.trim().isEmpty()) q.like(Booking::getBookingNo, keyword.trim());
        q.orderByDesc(Booking::getClassTime);

        Page<Booking> p = bookingMapper.selectPage(new Page<>(page, size), q);
        List<Map<String, Object>> records = new ArrayList<>();
        Map<Long, String> coachNames = memberService.coachNameMap();
        for (Booking b : p.getRecords()) {
            records.add(mapOf(b, coachNames));
        }
        return PageResult.of(records, p.getTotal(), page, size);
    }

    public List<Map<String, Object>> mine(Long userId) {
        Member m = memberMapper.selectOne(new LambdaQueryWrapper<Member>().eq(Member::getUserId, userId).last("limit 1"));
        if (m == null) return Collections.emptyList();
        Map<Long, String> coachNames = memberService.coachNameMap();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Booking b : bookingMapper.selectList(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getMemberId, m.getId()).orderByDesc(Booking::getClassTime))) {
            list.add(mapOf(b, coachNames));
        }
        return list;
    }

    /** 教练今日课程（工作台） */
    public List<Map<String, Object>> todayOfCoach(Long coachId) {
        LocalDate today = LocalDate.now();
        List<Booking> list = bookingMapper.selectList(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getCoachId, coachId)
                .ge(Booking::getClassTime, today + " 00:00:00")
                .le(Booking::getClassTime, today + " 23:59:59")
                .orderByAsc(Booking::getClassTime));
        Map<Long, String> coachNames = memberService.coachNameMap();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Booking b : list) out.add(mapOf(b, coachNames));
        return out;
    }

    /**
     * 约课：会员选课包 + 时段。
     * 校验顺序按业务优先级：课包有效性 → 时段可用性 → 冲突 → 落库并占档。
     */
    @Transactional
    public Booking create(Long packageId, LocalDateTime classTime, Long memberId) {
        if (packageId == null) throw new BizException(400, "请选择课包");
        if (classTime == null) throw new BizException(400, "请选择上课时间");
        if (!classTime.isAfter(LocalDateTime.now())) throw new BizException(400, "上课时间必须晚于当前时间");

        CoursePackage cp = packageMapper.selectById(packageId);
        if (cp == null) throw new BizException(404, "课包不存在");
        Member m;
        if (UserContext.isMember()) {
            m = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                    .eq(Member::getUserId, UserContext.id()).last("limit 1"));
            if (m == null) throw new BizException(400, "请先完善会员档案");
            if (!cp.getMemberId().equals(m.getId())) throw new BizException(403, "只能为自己的课包约课");
        } else {
            m = memberMapper.selectById(memberId == null ? cp.getMemberId() : memberId);
        }
        if (cp.getExpireDate() != null && cp.getExpireDate().isBefore(LocalDate.now())) {
            cp.setStatus(3);
            packageMapper.updateById(cp);
            throw new BizException(400, "课包已过期，续费后可继续约课");
        }
        if (cp.getUsedSessions() >= cp.getTotalSessions()) {
            cp.setStatus(2);
            packageMapper.updateById(cp);
            throw new BizException(400, "课包课时已用完，请先续课");
        }
        // 同一教练同一时段只能有一名会员
        Long conflict = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getCoachId, cp.getCoachId())
                .eq(Booking::getClassTime, classTime)
                .in(Booking::getStatus, 0, 1));
        if (conflict != null && conflict > 0) throw new BizException(400, "该时段已被其他会员预约，请换个时间");
        if (!scheduleService.occupy(cp.getCoachId(), classTime)) {
            throw new BizException(400, "该时段教练已约满或停课，请选择其他档期");
        }

        Booking b = new Booking();
        long count = bookingMapper.selectCount(null);
        b.setBookingNo("BK" + LocalDate.now().getYear() + String.format("%05d", (int) count + 1));
        b.setPackageId(cp.getId());
        b.setMemberId(cp.getMemberId());
        b.setCoachId(cp.getCoachId());
        b.setClassTime(classTime);
        b.setDurationMin(60);
        b.setStatus(0);
        b.setCreateTime(LocalDateTime.now());
        b.setUpdateTime(LocalDateTime.now());
        bookingMapper.insert(b);
        return b;
    }

    /**
     * 取消约课：提前 4 小时以上不扣课；4 小时内算爽约，扣 1 节并记录原因。
     */
    @Transactional
    public Map<String, Object> cancel(Long id, String reason) {
        Booking b = bookingMapper.selectById(id);
        if (b == null) throw new BizException(404, "约课记录不存在");
        if (b.getStatus() != 0) throw new BizException(400, "该课程已结束，不能取消");
        if (UserContext.isMember()) {
            Member m = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                    .eq(Member::getUserId, UserContext.id()).last("limit 1"));
            if (m == null || !m.getId().equals(b.getMemberId())) throw new BizException(403, "只能取消自己的约课");
        }
        long hours = Duration.between(LocalDateTime.now(), b.getClassTime()).toHours();
        boolean free = hours >= cancelFreeHours;
        b.setStatus(free ? 2 : 3);
        b.setCancelReason(reason);
        b.setUpdateTime(LocalDateTime.now());
        bookingMapper.updateById(b);
        scheduleService.release(b.getCoachId(), b.getClassTime());

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("free", free);
        r.put("hours", hours);
        if (!free) {
            CoursePackage cp = packageMapper.selectById(b.getPackageId());
            if (cp != null) {
                cp.setUsedSessions(Math.min(cp.getTotalSessions(), cp.getUsedSessions() + 1));
                if (cp.getUsedSessions() >= cp.getTotalSessions()) cp.setStatus(2);
                cp.setUpdateTime(LocalDateTime.now());
                packageMapper.updateById(cp);
                r.put("remainSessions", cp.getTotalSessions() - cp.getUsedSessions());
            }
            r.put("message", "距开课不足 " + cancelFreeHours + " 小时，按爽约处理，扣 1 节");
        } else {
            r.put("message", "已取消，本次不扣课时");
        }
        return r;
    }

    /** 消课：教练确认后扣 1 节，课包用完自动置为「用完」 */
    @Transactional
    public Map<String, Object> finish(Long id, String coachNote) {
        Booking b = bookingMapper.selectById(id);
        if (b == null) throw new BizException(404, "约课记录不存在");
        if (b.getStatus() == 1) throw new BizException(400, "该课程已消课，请勿重复操作");
        if (b.getStatus() != 0) throw new BizException(400, "只有待上课程可以消课");
        if (UserContext.isCoach() && !UserContext.id().equals(b.getCoachId())) {
            throw new BizException(403, "只能消自己名下的课程");
        }
        b.setStatus(1);
        b.setCoachNote(coachNote);
        b.setFinishTime(LocalDateTime.now());
        b.setUpdateTime(LocalDateTime.now());
        bookingMapper.updateById(b);

        CoursePackage cp = packageMapper.selectById(b.getPackageId());
        if (cp != null) {
            cp.setUsedSessions(Math.min(cp.getTotalSessions(), cp.getUsedSessions() + 1));
            cp.setStatus(cp.getUsedSessions() >= cp.getTotalSessions() ? 2 : 1);
            cp.setUpdateTime(LocalDateTime.now());
            packageMapper.updateById(cp);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("remainSessions", cp == null ? 0 : cp.getTotalSessions() - cp.getUsedSessions());
        r.put("message", "消课成功，已扣 1 节");
        return r;
    }

    public Long myMemberId() {
        Member m = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getUserId, UserContext.id()).last("limit 1"));
        return m == null ? -1L : m.getId();
    }

    private Map<String, Object> mapOf(Booking b, Map<Long, String> coachNames) {
        Member m = memberMapper.selectById(b.getMemberId());
        CoursePackage cp = packageMapper.selectById(b.getPackageId());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", b.getId());
        r.put("bookingNo", b.getBookingNo());
        r.put("packageId", b.getPackageId());
        r.put("packageNo", cp == null ? null : cp.getPackageNo());
        r.put("memberId", b.getMemberId());
        r.put("memberName", m == null ? "-" : m.getName());
        r.put("memberPhone", m == null ? null : m.getPhone());
        r.put("avatar", m == null ? null : m.getAvatar());
        r.put("goals", m == null ? null : m.getGoal());
        r.put("coachId", b.getCoachId());
        r.put("coachName", coachNames.getOrDefault(b.getCoachId(), "-"));
        r.put("classTime", b.getClassTime());
        r.put("durationMin", b.getDurationMin());
        r.put("status", b.getStatus());
        r.put("cancelReason", b.getCancelReason());
        r.put("coachNote", b.getCoachNote());
        r.put("finishTime", b.getFinishTime());
        r.put("createTime", b.getCreateTime());
        r.put("remainSessions", cp == null ? 0 : cp.getTotalSessions() - cp.getUsedSessions());
        // 会员端显示「几小时后上课」，不足 4 小时提示取消会扣课
        if (b.getStatus() == 0) {
            long hours = Duration.between(LocalDateTime.now(), b.getClassTime()).toHours();
            r.put("hoursLeft", hours);
            r.put("cancelWillCharge", hours < cancelFreeHours);
        }
        return r;
    }
}
