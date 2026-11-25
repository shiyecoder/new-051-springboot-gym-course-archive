package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gym.fit.common.UserContext;
import com.gym.fit.entity.*;
import com.gym.fit.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

/**
 * 统计：店长看板、教练工作台、会员首页。
 * 数据量小（单店几百条），直接在内存聚合，避免为图表写一堆 XML SQL。
 */
@Service
public class StatService {

    @Autowired private MemberMapper memberMapper;
    @Autowired private CoursePackageMapper packageMapper;
    @Autowired private BookingMapper bookingMapper;
    @Autowired private CoachReviewMapper reviewMapper;
    @Autowired private PackageProductMapper productMapper;
    @Autowired private TrainingPlanMapper planMapper;
    @Autowired private BodyTestMapper bodyTestMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private MemberService memberService;
    @Autowired private ScheduleService scheduleService;
    @Autowired private ReviewService reviewService;

    /** 店长看板：6 张 KPI + 7 个图表，整页一屏 */
    public Map<String, Object> dashboard() {
        Map<String, Object> data = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();

        long memberCount = count(memberMapper.selectCount(new LambdaQueryWrapper<Member>().eq(Member::getStatus, 1)));
        long activePackages = count(packageMapper.selectCount(new LambdaQueryWrapper<CoursePackage>().eq(CoursePackage::getStatus, 1)));
        List<Booking> todayList = bookingMapper.selectList(new LambdaQueryWrapper<Booking>()
                .ge(Booking::getClassTime, today + " 00:00:00")
                .le(Booking::getClassTime, today + " 23:59:59"));
        long todayClasses = todayList.size();
        long todayPending = todayList.stream().filter(b -> b.getStatus() == 0).count();

        List<CoursePackage> packages = packageMapper.selectList(null);
        BigDecimal monthRevenue = BigDecimal.ZERO;
        YearMonth thisMonth = YearMonth.now();
        for (CoursePackage cp : packages) {
            if (cp.getCreateTime() != null && YearMonth.from(cp.getCreateTime()).equals(thisMonth)) {
                monthRevenue = monthRevenue.add(cp.getAmount() == null ? BigDecimal.ZERO : cp.getAmount());
            }
        }
        List<Member> members = memberMapper.selectList(null);
        long monthNew = members.stream().filter(m -> m.getJoinDate() != null
                && YearMonth.from(m.getJoinDate()).equals(thisMonth)).count();
        long expiring = 0;
        for (CoursePackage cp : packages) {
            if (cp.getStatus() != null && cp.getStatus() == 1 && cp.getExpireDate() != null) {
                long d = today.until(cp.getExpireDate()).getDays();
                if (d >= 0 && d <= 15) expiring++;
            }
        }

        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("memberCount", memberCount);
        kpi.put("activePackages", activePackages);
        kpi.put("todayClasses", todayClasses);
        kpi.put("todayPending", todayPending);
        kpi.put("monthRevenue", monthRevenue);
        kpi.put("monthNewMembers", monthNew);
        kpi.put("expiring", expiring);
        data.put("kpi", kpi);

        // 1) 近 6 个月营收
        List<String> months = lastMonths(6);
        Map<String, BigDecimal> revenueByMonth = new LinkedHashMap<>();
        Map<String, Integer> newByMonth = new LinkedHashMap<>();
        for (String m : months) { revenueByMonth.put(m, BigDecimal.ZERO); newByMonth.put(m, 0); }
        for (CoursePackage cp : packages) {
            if (cp.getCreateTime() == null) continue;
            String k = YearMonth.from(cp.getCreateTime()).toString();
            if (revenueByMonth.containsKey(k)) {
                revenueByMonth.put(k, revenueByMonth.get(k).add(cp.getAmount() == null ? BigDecimal.ZERO : cp.getAmount()));
            }
        }
        for (Member m : members) {
            if (m.getJoinDate() == null) continue;
            String k = YearMonth.from(m.getJoinDate()).toString();
            if (newByMonth.containsKey(k)) newByMonth.put(k, newByMonth.get(k) + 1);
        }
        data.put("months", months);
        data.put("revenueTrend", new ArrayList<>(revenueByMonth.values()));
        data.put("newMemberTrend", new ArrayList<>(newByMonth.values()));

        // 2) 会员目标分布
        Map<String, Integer> goalDist = new LinkedHashMap<>();
        for (Member m : members) {
            goalDist.merge(m.getGoal() == null ? "未设置" : m.getGoal(), 1, Integer::sum);
        }
        data.put("goalDist", distList(goalDist));

        // 3) 教练课时排行（已完成课程数）
        List<Booking> allBookings = bookingMapper.selectList(null);
        Map<Long, Integer> coachSessions = new LinkedHashMap<>();
        Map<Integer, Integer> statusDist = new LinkedHashMap<>();
        int[] weekday = new int[7];
        for (Booking b : allBookings) {
            statusDist.merge(b.getStatus(), 1, Integer::sum);
            if (b.getStatus() == 1) {
                coachSessions.merge(b.getCoachId(), 1, Integer::sum);
                weekday[b.getClassTime().getDayOfWeek().getValue() - 1]++;
            }
        }
        Map<Long, String> coachNames = memberService.coachNameMap();
        List<Map<String, Object>> rank = new ArrayList<>();
        coachSessions.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(6)
                .forEach(e -> {
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("name", coachNames.getOrDefault(e.getKey(), "教练" + e.getKey()));
                    r.put("value", e.getValue());
                    rank.add(r);
                });
        data.put("coachRank", rank);

        // 4) 约课状态分布
        List<Map<String, Object>> statusList = new ArrayList<>();
        String[] sn = {"待上", "已完成", "已取消", "爽约"};
        for (int i = 0; i < 4; i++) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("name", sn[i]);
            r.put("value", statusDist.getOrDefault(i, 0));
            statusList.add(r);
        }
        data.put("bookingStatus", statusList);

        // 5) 周一~周日到店分布
        List<Map<String, Object>> weekDist = new ArrayList<>();
        String[] wn = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
        for (int i = 0; i < 7; i++) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("name", wn[i]);
            r.put("value", weekday[i]);
            weekDist.add(r);
        }
        data.put("weekDist", weekDist);

        // 6) 课包销量（按产品）
        Map<Long, Integer> soldCount = new LinkedHashMap<>();
        Map<Long, BigDecimal> soldAmount = new LinkedHashMap<>();
        for (CoursePackage cp : packages) {
            if (cp.getProductId() == null) continue;
            soldCount.merge(cp.getProductId(), 1, Integer::sum);
            soldAmount.merge(cp.getProductId(),
                    cp.getAmount() == null ? BigDecimal.ZERO : cp.getAmount(), BigDecimal::add);
        }
        List<Map<String, Object>> sales = new ArrayList<>();
        for (PackageProduct pr : productMapper.selectList(new LambdaQueryWrapper<PackageProduct>().orderByAsc(PackageProduct::getSort))) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("name", pr.getName());
            r.put("count", soldCount.getOrDefault(pr.getId(), 0));
            r.put("amount", soldAmount.getOrDefault(pr.getId(), BigDecimal.ZERO));
            sales.add(r);
        }
        data.put("productSales", sales);

        // 7) 今日课程表（看板底部列表）
        List<Map<String, Object>> todayRows = new ArrayList<>();
        for (Booking b : todayList) {
            Member m = memberMapper.selectById(b.getMemberId());
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", b.getId());
            r.put("bookingNo", b.getBookingNo());
            r.put("time", b.getClassTime().toLocalTime().toString().substring(0, 5));
            r.put("memberName", m == null ? "-" : m.getName());
            r.put("coachName", coachNames.getOrDefault(b.getCoachId(), "-"));
            r.put("status", b.getStatus());
            todayRows.add(r);
        }
        todayRows.sort(Comparator.comparing(a -> String.valueOf(a.get("time"))));
        data.put("todayList", todayRows);
        return data;
    }

    /** 顶部胶囊与侧边栏角标：按角色返回待办数量 */
    public Map<String, Object> workbench() {
        Map<String, Object> m = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        String role = UserContext.role();
        if ("member".equals(role)) {
            Member mb = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                    .eq(Member::getUserId, UserContext.id()).last("limit 1"));
            if (mb == null) {
                m.put("remainSessions", 0);
                m.put("upcoming", 0);
                return m;
            }
            List<CoursePackage> pkgs = packageMapper.selectList(new LambdaQueryWrapper<CoursePackage>()
                    .eq(CoursePackage::getMemberId, mb.getId()).eq(CoursePackage::getStatus, 1));
            int remain = 0;
            for (CoursePackage cp : pkgs) remain += cp.getTotalSessions() - cp.getUsedSessions();
            long upcoming = count(bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                    .eq(Booking::getMemberId, mb.getId()).eq(Booking::getStatus, 0)
                    .ge(Booking::getClassTime, LocalDateTime.now())));
            m.put("remainSessions", remain);
            m.put("upcoming", upcoming);
            m.put("expiring", pkgs.stream().filter(p -> p.getExpireDate() != null
                    && today.until(p.getExpireDate()).getDays() <= 15).count());
            return m;
        }
        if ("coach".equals(role)) {
            Long cid = UserContext.id();
            List<Booking> todayList = bookingMapper.selectList(new LambdaQueryWrapper<Booking>()
                    .eq(Booking::getCoachId, cid)
                    .ge(Booking::getClassTime, today + " 00:00:00")
                    .le(Booking::getClassTime, today + " 23:59:59"));
            long pending = todayList.stream().filter(b -> b.getStatus() == 0).count();
            Long monthFinished = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                    .eq(Booking::getCoachId, cid).eq(Booking::getStatus, 1)
                    .ge(Booking::getFinishTime, YearMonth.now().atDay(1) + " 00:00:00"));
            Long myMembers = memberMapper.selectCount(new LambdaQueryWrapper<Member>()
                    .eq(Member::getCoachId, cid).eq(Member::getStatus, 1));
            Long planCount = planMapper.selectCount(new LambdaQueryWrapper<TrainingPlan>()
                    .eq(TrainingPlan::getCoachId, cid).eq(TrainingPlan::getStatus, 1));
            Map<Long, Map<String, Object>> summary = reviewService.summary();
            Map<String, Object> mine = summary.get(cid);
            m.put("todayClasses", todayList.size());
            m.put("pendingFinish", pending);
            m.put("monthFinished", monthFinished == null ? 0 : monthFinished);
            m.put("myMembers", myMembers == null ? 0 : myMembers);
            m.put("planCount", planCount == null ? 0 : planCount);
            m.put("avgScore", mine == null ? 0 : mine.get("avg"));
            return m;
        }
        List<Booking> todayList = bookingMapper.selectList(new LambdaQueryWrapper<Booking>()
                .ge(Booking::getClassTime, today + " 00:00:00")
                .le(Booking::getClassTime, today + " 23:59:59"));
        m.put("todayClasses", todayList.size());
        m.put("pendingFinish", todayList.stream().filter(b -> b.getStatus() == 0).count());
        long expiring = 0;
        for (CoursePackage cp : packageMapper.selectList(new LambdaQueryWrapper<CoursePackage>().eq(CoursePackage::getStatus, 1))) {
            long d = today.until(cp.getExpireDate()).getDays();
            if (d >= 0 && d <= 15) expiring++;
        }
        m.put("expiring", expiring);
        m.put("expiringSoon", expiring);
        m.put("pendingPlan", count(planMapper.selectCount(new LambdaQueryWrapper<TrainingPlan>().eq(TrainingPlan::getStatus, 1))));
        return m;
    }

    /** 会员首页：我的教练、下一节课、课时、体测变化、计划进度 */
    public Map<String, Object> memberHome() {
        Member mb = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getUserId, UserContext.id()).last("limit 1"));
        Map<String, Object> data = new LinkedHashMap<>();
        if (mb == null) return data;
        Map<Long, String> coachNames = memberService.coachNameMap();
        data.put("member", Map.of("id", mb.getId(), "name", mb.getName(), "memberNo", mb.getMemberNo(),
                "goal", mb.getGoal() == null ? "" : mb.getGoal(), "joinDate", mb.getJoinDate(),
                "avatar", mb.getAvatar() == null ? "" : mb.getAvatar(), "coachId", mb.getCoachId() == null ? 0 : mb.getCoachId()));
        data.put("coachName", mb.getCoachId() == null ? "" : coachNames.getOrDefault(mb.getCoachId(), ""));
        SysUser coach = mb.getCoachId() == null ? null : userMapper.selectById(mb.getCoachId());
        if (coach != null) {
            data.put("coachAvatar", coach.getAvatar());
            data.put("coachPhone", coach.getPhone());
        }
        List<CoursePackage> pkgs = packageMapper.selectList(new LambdaQueryWrapper<CoursePackage>()
                .eq(CoursePackage::getMemberId, mb.getId()).orderByAsc(CoursePackage::getStatus));
        int remain = 0;
        for (CoursePackage cp : pkgs) if (cp.getStatus() == 1) remain += cp.getTotalSessions() - cp.getUsedSessions();
        data.put("remainSessions", remain);
        data.put("packages", pkgs);

        Booking next = bookingMapper.selectOne(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getMemberId, mb.getId()).eq(Booking::getStatus, 0)
                .ge(Booking::getClassTime, LocalDateTime.now())
                .orderByAsc(Booking::getClassTime).last("limit 1"));
        data.put("nextBooking", next);
        Long finished = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getMemberId, mb.getId()).eq(Booking::getStatus, 1));
        data.put("finishedCount", finished == null ? 0 : finished);

        List<BodyTest> tests = bodyTestMapper.selectList(new LambdaQueryWrapper<BodyTest>()
                .eq(BodyTest::getMemberId, mb.getId()).orderByAsc(BodyTest::getTestDate));
        data.put("bodyTests", tests);
        List<TrainingPlan> plans = planMapper.selectList(new LambdaQueryWrapper<TrainingPlan>()
                .eq(TrainingPlan::getMemberId, mb.getId()).orderByDesc(TrainingPlan::getCycleStart));
        data.put("plan", plans.isEmpty() ? null : plans.get(0));
        data.put("planCount", plans.size());
        return data;
    }

    private List<String> lastMonths(int n) {
        List<String> list = new ArrayList<>();
        YearMonth now = YearMonth.now();
        for (int i = n - 1; i >= 0; i--) list.add(now.minusMonths(i).toString());
        return list;
    }

    private List<Map<String, Object>> distList(Map<String, Integer> map) {
        List<Map<String, Object>> list = new ArrayList<>();
        map.forEach((k, v) -> {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("name", k);
            r.put("value", v);
            list.add(r);
        });
        list.sort((a, b) -> (int) b.get("value") - (int) a.get("value"));
        return list;
    }

    private long count(Long v) { return v == null ? 0 : v; }
}
