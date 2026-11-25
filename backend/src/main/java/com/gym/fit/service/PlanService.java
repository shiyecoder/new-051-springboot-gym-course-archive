package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gym.fit.common.BizException;
import com.gym.fit.common.PageResult;
import com.gym.fit.common.UserContext;
import com.gym.fit.entity.*;
import com.gym.fit.mapper.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 训练计划：按周制定、执行勾选、复测后调整（需求文档 3.3）。
 * content 存 JSON 数组：[{week,focus,items:[{name,sets,reps,load}]}]
 */
@Service
public class PlanService {

    @Autowired private TrainingPlanMapper planMapper;
    @Autowired private PlanExecuteMapper executeMapper;
    @Autowired private MemberMapper memberMapper;
    @Autowired private MemberService memberService;

    private final ObjectMapper om = new ObjectMapper();

    public PageResult<Map<String, Object>> page(long page, long size, Long memberId, Long coachId, Integer status) {
        LambdaQueryWrapper<TrainingPlan> q = new LambdaQueryWrapper<>();
        if (coachId != null) q.eq(TrainingPlan::getCoachId, coachId);
        if (memberId != null) q.eq(TrainingPlan::getMemberId, memberId);
        if (status != null) q.eq(TrainingPlan::getStatus, status);
        if ("coach".equals(UserContext.role())) q.eq(TrainingPlan::getCoachId, UserContext.id());
        q.orderByDesc(TrainingPlan::getCycleStart).orderByDesc(TrainingPlan::getId);

        Page<TrainingPlan> p = planMapper.selectPage(new Page<>(page, size), q);
        Map<Long, String> coachNames = memberService.coachNameMap();
        List<Map<String, Object>> records = new ArrayList<>();
        for (TrainingPlan tp : p.getRecords()) {
            Map<String, Object> r = mapOf(tp, coachNames);
            Long execCount = executeMapper.selectCount(new LambdaQueryWrapper<PlanExecute>()
                    .eq(PlanExecute::getPlanId, tp.getId()));
            r.put("execCount", execCount == null ? 0 : execCount);
            records.add(r);
        }
        return PageResult.of(records, p.getTotal(), page, size);
    }

    public Map<String, Object> detail(Long id) {
        TrainingPlan tp = planMapper.selectById(id);
        if (tp == null) throw new BizException(404, "训练计划不存在");
        Map<String, Object> r = mapOf(tp, memberService.coachNameMap());
        List<PlanExecute> execs = executeMapper.selectList(new LambdaQueryWrapper<PlanExecute>()
                .eq(PlanExecute::getPlanId, id).orderByAsc(PlanExecute::getExecDate));
        r.put("executes", execs);
        r.put("weeks", parseContent(tp.getContent()));
        return r;
    }

    @Transactional
    public TrainingPlan save(TrainingPlan tp) {
        if (tp.getMemberId() == null) throw new BizException(400, "请选择会员");
        if (tp.getCycleStart() == null) tp.setCycleStart(LocalDate.now());
        if (tp.getCycleWeeks() == null || tp.getCycleWeeks() <= 0) tp.setCycleWeeks(4);
        if (tp.getContent() == null || tp.getContent().trim().isEmpty()) throw new BizException(400, "请填写每周安排");
        try {
            om.readTree(tp.getContent());
        } catch (Exception e) {
            throw new BizException(400, "每周安排必须是合法的 JSON");
        }
        if (tp.getCoachId() == null) tp.setCoachId(UserContext.id());
        if (tp.getId() == null) {
            long count = planMapper.selectCount(null);
            tp.setPlanNo("PL" + LocalDate.now().getYear() + String.format("%04d", (int) count + 1));
            if (tp.getStatus() == null) tp.setStatus(1);
            tp.setCreateTime(LocalDateTime.now());
            tp.setUpdateTime(LocalDateTime.now());
            planMapper.insert(tp);
        } else {
            tp.setUpdateTime(LocalDateTime.now());
            planMapper.updateById(tp);
        }
        return tp;
    }

    /** 执行记录：每次课后勾选完成项，写一条 plan_execute */
    @Transactional
    public PlanExecute execute(Long planId, Integer weekNo, String doneItems, Integer completion, String note) {
        TrainingPlan tp = planMapper.selectById(planId);
        if (tp == null) throw new BizException(404, "训练计划不存在");
        PlanExecute e = new PlanExecute();
        e.setPlanId(planId);
        e.setMemberId(tp.getMemberId());
        e.setExecDate(LocalDate.now());
        e.setWeekNo(weekNo == null ? 1 : weekNo);
        e.setDoneItems(doneItems);
        e.setCompletion(completion == null ? 100 : completion);
        e.setCoachNote(note);
        e.setCreateTime(LocalDateTime.now());
        e.setUpdateTime(LocalDateTime.now());
        executeMapper.insert(e);
        return e;
    }

    public void remove(Long id) {
        planMapper.deleteById(id);
    }

    public List<Map<String, Object>> mine(Long userId) {
        Member m = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getUserId, userId).last("limit 1"));
        if (m == null) return Collections.emptyList();
        Map<Long, String> coachNames = memberService.coachNameMap();
        List<Map<String, Object>> out = new ArrayList<>();
        for (TrainingPlan tp : planMapper.selectList(new LambdaQueryWrapper<TrainingPlan>()
                .eq(TrainingPlan::getMemberId, m.getId()).orderByDesc(TrainingPlan::getCycleStart))) {
            Map<String, Object> r = mapOf(tp, coachNames);
            r.put("weeks", parseContent(tp.getContent()));
            List<PlanExecute> execs = executeMapper.selectList(new LambdaQueryWrapper<PlanExecute>()
                    .eq(PlanExecute::getPlanId, tp.getId()).orderByDesc(PlanExecute::getExecDate));
            r.put("executes", execs);
            out.add(r);
        }
        return out;
    }

    private List<Map<String, Object>> parseContent(String json) {
        try {
            return om.readValue(json, List.class);
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private Map<String, Object> mapOf(TrainingPlan tp, Map<Long, String> coachNames) {
        Member m = memberMapper.selectById(tp.getMemberId());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", tp.getId());
        r.put("planNo", tp.getPlanNo());
        r.put("memberId", tp.getMemberId());
        r.put("memberName", m == null ? "-" : m.getName());
        r.put("avatar", m == null ? null : m.getAvatar());
        r.put("goal", m == null ? null : m.getGoal());
        r.put("coachId", tp.getCoachId());
        r.put("coachName", coachNames.getOrDefault(tp.getCoachId(), "-"));
        r.put("cycleStart", tp.getCycleStart());
        r.put("cycleWeeks", tp.getCycleWeeks());
        r.put("target", tp.getTarget());
        r.put("status", tp.getStatus());
        r.put("createTime", tp.getCreateTime());
        // 周期进度：已过几周 / 总周数
        long passed = LocalDate.now().toEpochDay() - tp.getCycleStart().toEpochDay();
        r.put("currentWeek", Math.max(1, Math.min(tp.getCycleWeeks(), (int) (passed / 7) + 1)));
        return r;
    }
}
