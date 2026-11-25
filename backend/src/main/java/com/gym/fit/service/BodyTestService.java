package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gym.fit.common.BizException;
import com.gym.fit.common.PageResult;
import com.gym.fit.common.UserContext;
import com.gym.fit.entity.BodyTest;
import com.gym.fit.entity.Member;
import com.gym.fit.mapper.BodyTestMapper;
import com.gym.fit.mapper.MemberMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 体测档案：录入、列表、对比趋势与达标评估（需求文档 3.1）。
 * 对比图由前端 ECharts 画，这里只给时间序列与环比差值。
 */
@Service
public class BodyTestService {

    @Autowired private BodyTestMapper testMapper;
    @Autowired private MemberMapper memberMapper;
    @Autowired private MemberService memberService;

    public PageResult<Map<String, Object>> page(long page, long size, Long memberId, Long coachId,
                                                String startDate, String endDate) {
        LambdaQueryWrapper<BodyTest> q = new LambdaQueryWrapper<>();
        if (memberId != null) q.eq(BodyTest::getMemberId, memberId);
        if (coachId != null) q.eq(BodyTest::getCoachId, coachId);
        if (startDate != null && !startDate.isEmpty()) q.ge(BodyTest::getTestDate, startDate);
        if (endDate != null && !endDate.isEmpty()) q.le(BodyTest::getTestDate, endDate);
        q.orderByDesc(BodyTest::getTestDate).orderByDesc(BodyTest::getId);

        Page<BodyTest> p = testMapper.selectPage(new Page<>(page, size), q);
        Map<Long, String> coachNames = memberService.coachNameMap();
        Map<Long, Member> members = new LinkedHashMap<>();
        List<Map<String, Object>> records = new ArrayList<>();
        for (BodyTest t : p.getRecords()) {
            Member m = members.computeIfAbsent(t.getMemberId(), id -> memberMapper.selectById(id));
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", t.getId());
            r.put("memberId", t.getMemberId());
            r.put("memberName", m == null ? "-" : m.getName());
            r.put("avatar", m == null ? null : m.getAvatar());
            r.put("goal", m == null ? null : m.getGoal());
            r.put("testDate", t.getTestDate());
            r.put("weight", t.getWeight());
            r.put("bodyFat", t.getBodyFat());
            r.put("muscle", t.getMuscle());
            r.put("waist", t.getWaist());
            r.put("hip", t.getHip());
            r.put("squatScore", t.getSquatScore());
            r.put("coachId", t.getCoachId());
            r.put("coachName", coachNames.getOrDefault(t.getCoachId(), "-"));
            r.put("remark", t.getRemark());
            r.put("createTime", t.getCreateTime());
            records.add(r);
        }
        return PageResult.of(records, p.getTotal(), page, size);
    }

    @Transactional
    public BodyTest add(BodyTest t) {
        if (t.getMemberId() == null) throw new BizException(400, "请选择会员");
        if (t.getWeight() == null) throw new BizException(400, "请填写体重");
        Member m = memberMapper.selectById(t.getMemberId());
        if (m == null) throw new BizException(404, "会员不存在");
        if (t.getTestDate() == null) t.setTestDate(LocalDate.now());
        if (t.getCoachId() == null) t.setCoachId(UserContext.id());
        t.setCreateTime(LocalDateTime.now());
        t.setUpdateTime(LocalDateTime.now());
        testMapper.insert(t);
        return t;
    }

    public void remove(Long id) {
        testMapper.deleteById(id);
    }

    public BodyTest latest(Long memberId) {
        return testMapper.selectOne(new LambdaQueryWrapper<BodyTest>()
                .eq(BodyTest::getMemberId, memberId)
                .orderByDesc(BodyTest::getTestDate).last("limit 1"));
    }

    /**
     * 体测对比：返回时间序列 + 首末差值 + 达标判断。
     * months 只取近 N 个月的数据，默认 12。
     */
    public Map<String, Object> trend(Long memberId, Integer months) {
        Member m = memberMapper.selectById(memberId);
        if (m == null) throw new BizException(404, "会员不存在");
        int span = months == null || months <= 0 ? 12 : months;
        LocalDate from = LocalDate.now().minusMonths(span);
        List<BodyTest> tests = testMapper.selectList(new LambdaQueryWrapper<BodyTest>()
                .eq(BodyTest::getMemberId, memberId)
                .ge(BodyTest::getTestDate, from)
                .orderByAsc(BodyTest::getTestDate));
        List<Map<String, Object>> points = new ArrayList<>();
        for (BodyTest t : tests) {
            Map<String, Object> p = new LinkedHashMap<>();
            p.put("id", t.getId());
            p.put("testDate", t.getTestDate());
            p.put("weight", t.getWeight());
            p.put("bodyFat", t.getBodyFat());
            p.put("muscle", t.getMuscle());
            p.put("waist", t.getWaist());
            p.put("hip", t.getHip());
            p.put("squatScore", t.getSquatScore());
            points.add(p);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("member", Map.of(
                "id", m.getId(), "name", m.getName(), "goal", m.getGoal(),
                "avatar", m.getAvatar(), "height", m.getHeight(), "joinDate", m.getJoinDate()));
        data.put("points", points);

        if (tests.size() >= 2) {
            BodyTest first = tests.get(0);
            BodyTest last = tests.get(tests.size() - 1);
            Map<String, Object> delta = new LinkedHashMap<>();
            delta.put("weight", diff(first.getWeight(), last.getWeight()));
            delta.put("bodyFat", diff(first.getBodyFat(), last.getBodyFat()));
            delta.put("muscle", diff(first.getMuscle(), last.getMuscle()));
            delta.put("waist", diff(first.getWaist(), last.getWaist()));
            delta.put("squatScore", diffInt(first.getSquatScore(), last.getSquatScore()));
            delta.put("days", ChronoUnit.DAYS.between(first.getTestDate(), last.getTestDate()));
            data.put("delta", delta);
            data.put("evaluation", evaluate(m.getGoal(), delta));
        } else {
            data.put("delta", Collections.emptyMap());
            data.put("evaluation", Map.of("level", "insufficient", "text", "体测次数不足 2 次，暂无法对比"));
        }
        return data;
    }

    /** 按会员目标判断达标：方向对且幅度够才算达标 */
    private Map<String, Object> evaluate(String goal, Map<String, Object> d) {
        double weight = num(d.get("weight"));
        double fat = num(d.get("bodyFat"));
        double muscle = num(d.get("muscle"));
        double waist = num(d.get("waist"));
        String level;
        String text;
        if ("增肌".equals(goal)) {
            if (muscle >= 0.8 && weight > 0) {
                level = "achieve";
                text = "肌肉量增加 " + fmt(muscle) + "kg，增肌方向达标";
            } else if (muscle > 0) {
                level = "close";
                text = "肌肉量增加 " + fmt(muscle) + "kg，还未到 0.8kg 的阶段目标";
            } else {
                level = "miss";
                text = "肌肉量未增长，需要复查训练容量与热量摄入";
            }
        } else if ("减脂".equals(goal)) {
            if (fat <= -2.0 && waist < 0) {
                level = "achieve";
                text = "体脂下降 " + fmt(Math.abs(fat)) + "%，腰围减少 " + fmt(Math.abs(waist)) + "cm，达标";
            } else if (fat < 0) {
                level = "close";
                text = "体脂下降 " + fmt(Math.abs(fat)) + "%，接近 2% 的阶段目标";
            } else {
                level = "miss";
                text = "体脂未下降，需要调整热量缺口与有氧频率";
            }
        } else if ("产后修复".equals(goal) || "体态矫正".equals(goal)) {
            int score = (int) num(d.get("squatScore"));
            if (score >= 10 || waist <= -2) {
                level = "achieve";
                text = "动作评估分提升 " + score + " 分，体态改善达标";
            } else if (score > 0) {
                level = "close";
                text = "动作评估分提升 " + score + " 分，继续按计划巩固";
            } else {
                level = "miss";
                text = "动作评估分没有提升，需要重新评估动作模式";
            }
        } else {
            if (weight < 0 && waist < 0) {
                level = "achieve";
                text = "体重与腰围同步下降，塑形效果达标";
            } else if (waist < 0) {
                level = "close";
                text = "腰围减少 " + fmt(Math.abs(waist)) + "cm，继续保持";
            } else {
                level = "miss";
                text = "围度没有变化，建议提高训练频率";
            }
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("level", level);
        r.put("text", text);
        r.put("goal", goal);
        return r;
    }

    private Object diff(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) return 0;
        return b.subtract(a).setScale(2, RoundingMode.HALF_UP);
    }

    private Object diffInt(Integer a, Integer b) {
        if (a == null || b == null) return 0;
        return b - a;
    }

    private double num(Object o) {
        if (o == null) return 0;
        if (o instanceof BigDecimal) return ((BigDecimal) o).doubleValue();
        if (o instanceof Number) return ((Number) o).doubleValue();
        return 0;
    }

    private String fmt(double v) {
        return String.format("%.2f", Math.abs(v));
    }
}
