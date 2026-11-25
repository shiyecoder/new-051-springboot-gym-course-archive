package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gym.fit.entity.*;
import com.gym.fit.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * 门户公开数据（免登录）：首页、教练团队、课包商城、公告。
 * 教练的擅长方向由他所带会员的目标分布推导，不额外维护字段。
 */
@Service
public class PublicService {

    @Autowired private SysUserMapper userMapper;
    @Autowired private MemberMapper memberMapper;
    @Autowired private MemberService memberService;
    @Autowired private PackageProductMapper productMapper;
    @Autowired private CoursePackageMapper packageMapper;
    @Autowired private BookingMapper bookingMapper;
    @Autowired private CoachReviewMapper reviewMapper;
    @Autowired private CoachScheduleMapper scheduleMapper;
    @Autowired private NoticeService noticeService;
    @Autowired private ReviewService reviewService;

    public Map<String, Object> home() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("stats", Map.of(
                "memberCount", memberMapper.selectCount(new LambdaQueryWrapper<Member>()),
                "coachCount", userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRoleCode, "coach")),
                "sessions", bookingMapper.selectCount(new LambdaQueryWrapper<Booking>().eq(Booking::getStatus, 1)),
                "productCount", productMapper.selectCount(new LambdaQueryWrapper<PackageProduct>().eq(PackageProduct::getStatus, 1))
        ));
        data.put("banners", Arrays.asList("/uploads/seed/venue/01.jpg", "/uploads/seed/venue/02.jpg",
                "/uploads/seed/course/01.jpg"));
        data.put("coaches", coaches());
        data.put("products", products());
        data.put("notices", noticeService.latest("all", 5));
        // 首页口碑：取 4 分以上的最新 6 条
        List<Map<String, Object>> reviews = new ArrayList<>();
        for (CoachReview r : reviewMapper.selectList(new LambdaQueryWrapper<CoachReview>()
                .ge(CoachReview::getScore, 4).orderByDesc(CoachReview::getCreateTime).last("limit 6"))) {
            reviews.add(reviewMap(r));
        }
        data.put("reviews", reviews);
        return data;
    }

    /** 教练团队：带擅长方向、已带会员数、课时数、评分 */
    public List<Map<String, Object>> coaches() {
        List<Map<String, Object>> list = new ArrayList<>();
        Map<Long, Map<String, Object>> summary = reviewService.summary();
        Map<Long, Integer> goalCount = new LinkedHashMap<>();
        Map<Long, String> leadGoal = new LinkedHashMap<>();
        for (Member m : memberMapper.selectList(null)) {
            if (m.getCoachId() == null) continue;
            goalCount.merge(m.getCoachId(), 1, Integer::sum);
            if (!leadGoal.containsKey(m.getCoachId())) leadGoal.put(m.getCoachId(), m.getGoal());
        }
        for (SysUser u : userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRoleCode, "coach").eq(SysUser::getStatus, 1).orderByAsc(SysUser::getId))) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", u.getId());
            r.put("name", u.getRealName());
            r.put("avatar", u.getAvatar());
            r.put("phone", u.getPhone());
            r.put("specialty", leadGoal.getOrDefault(u.getId(), "体态矫正"));
            r.put("memberCount", goalCount.getOrDefault(u.getId(), 0));
            Long sessions = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                    .eq(Booking::getCoachId, u.getId()).eq(Booking::getStatus, 1));
            r.put("sessions", sessions == null ? 0 : sessions);
            Map<String, Object> s = summary.get(u.getId());
            r.put("score", s == null ? 5.0 : s.get("avg"));
            r.put("reviewCount", s == null ? 0 : s.get("count"));
            // 未来 8 天剩余可约时段数
            long free = scheduleMapper.selectCount(new LambdaQueryWrapper<CoachSchedule>()
                    .eq(CoachSchedule::getCoachId, u.getId())
                    .ge(CoachSchedule::getWorkDate, LocalDate.now())
                    .lt(CoachSchedule::getWorkDate, LocalDate.now().plusDays(8))
                    .eq(CoachSchedule::getStatus, 1));
            r.put("freeSlots", free);
            list.add(r);
        }
        return list;
    }

    public List<Map<String, Object>> products() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (PackageProduct pr : productMapper.selectList(new LambdaQueryWrapper<PackageProduct>()
                .eq(PackageProduct::getStatus, 1).orderByAsc(PackageProduct::getSort))) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", pr.getId());
            r.put("code", pr.getCode());
            r.put("name", pr.getName());
            r.put("totalSessions", pr.getTotalSessions());
            r.put("price", pr.getPrice());
            r.put("validDays", pr.getValidDays());
            r.put("cover", pr.getCover());
            r.put("tags", pr.getTags());
            r.put("description", pr.getDescription());
            if (pr.getPrice() != null && pr.getTotalSessions() != null && pr.getTotalSessions() > 0) {
                r.put("unitPrice", pr.getPrice().divide(new BigDecimal(pr.getTotalSessions()), 0, BigDecimal.ROUND_HALF_UP));
            }
            Long sold = packageMapper.selectCount(new LambdaQueryWrapper<CoursePackage>()
                    .eq(CoursePackage::getProductId, pr.getId()));
            r.put("sold", sold == null ? 0 : sold);
            list.add(r);
        }
        return list;
    }

    public Map<String, Object> coachDetail(Long id) {
        for (Map<String, Object> c : coaches()) {
            if (id.equals(c.get("id"))) return c;
        }
        return Collections.emptyMap();
    }

    /** 公开评价（按教练筛选） */
    public List<Map<String, Object>> reviews(Long coachId, int limit) {
        LambdaQueryWrapper<CoachReview> q = new LambdaQueryWrapper<CoachReview>()
                .orderByDesc(CoachReview::getCreateTime);
        if (coachId != null) q.eq(CoachReview::getCoachId, coachId);
        q.last("limit " + limit);
        List<Map<String, Object>> list = new ArrayList<>();
        for (CoachReview r : reviewMapper.selectList(q)) list.add(reviewMap(r));
        return list;
    }

    private Map<String, Object> reviewMap(CoachReview r) {
        Member m = memberMapper.selectById(r.getMemberId());
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("id", r.getId());
        o.put("memberName", m == null ? "会员" : maskName(m.getName()));
        o.put("avatar", m == null ? null : m.getAvatar());
        o.put("goal", m == null ? null : m.getGoal());
        o.put("score", r.getScore());
        o.put("content", r.getContent());
        o.put("coachName", memberService.coachNameMap().getOrDefault(r.getCoachId(), ""));
        o.put("createTime", r.getCreateTime());
        return o;
    }

    /** 公开页面只显示姓 + 星号，保护会员隐私 */
    private String maskName(String name) {
        if (name == null || name.isEmpty()) return "会员";
        return name.charAt(0) + (name.length() > 2 ? "**" : "*");
    }
}
