package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gym.fit.common.BizException;
import com.gym.fit.common.PageResult;
import com.gym.fit.common.UserContext;
import com.gym.fit.entity.CoachReview;
import com.gym.fit.entity.Member;
import com.gym.fit.mapper.CoachReviewMapper;
import com.gym.fit.mapper.MemberMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/** 课程评价：会员评分 + 文字评价，教练可回复（需求文档 1.3 会员职责） */
@Service
public class ReviewService {

    @Autowired private CoachReviewMapper reviewMapper;
    @Autowired private MemberMapper memberMapper;
    @Autowired private MemberService memberService;

    public PageResult<Map<String, Object>> page(long page, long size, Long coachId, Integer score, String keyword) {
        LambdaQueryWrapper<CoachReview> q = new LambdaQueryWrapper<>();
        if ("coach".equals(UserContext.role())) q.eq(CoachReview::getCoachId, UserContext.id());
        if (coachId != null) q.eq(CoachReview::getCoachId, coachId);
        if (score != null) q.eq(CoachReview::getScore, score);
        if (keyword != null && !keyword.trim().isEmpty()) q.like(CoachReview::getContent, keyword.trim());
        q.orderByDesc(CoachReview::getCreateTime).orderByDesc(CoachReview::getId);

        Page<CoachReview> p = reviewMapper.selectPage(new Page<>(page, size), q);
        Map<Long, String> coachNames = memberService.coachNameMap();
        List<Map<String, Object>> records = new ArrayList<>();
        for (CoachReview r0 : p.getRecords()) {
            records.add(mapOf(r0, coachNames));
        }
        return PageResult.of(records, p.getTotal(), page, size);
    }

    @Transactional
    public CoachReview add(Long coachId, Integer score, String content, Long bookingId) {
        if (coachId == null) throw new BizException(400, "请选择教练");
        if (score == null || score < 1 || score > 5) throw new BizException(400, "评分需在 1-5 之间");
        if (content == null || content.trim().isEmpty()) throw new BizException(400, "请填写评价内容");
        Member m = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getUserId, UserContext.id()).last("limit 1"));
        if (m == null) throw new BizException(400, "请先完善会员档案");
        CoachReview r = new CoachReview();
        r.setMemberId(m.getId());
        r.setCoachId(coachId);
        r.setBookingId(bookingId);
        r.setScore(score);
        r.setContent(content.trim());
        r.setCreateTime(LocalDateTime.now());
        r.setUpdateTime(LocalDateTime.now());
        reviewMapper.insert(r);
        return r;
    }

    @Transactional
    public CoachReview reply(Long id, String reply) {
        CoachReview r = reviewMapper.selectById(id);
        if (r == null) throw new BizException(404, "评价不存在");
        if ("coach".equals(UserContext.role()) && !UserContext.id().equals(r.getCoachId())) {
            throw new BizException(403, "只能回复自己的评价");
        }
        if (reply == null || reply.trim().isEmpty()) throw new BizException(400, "请填写回复内容");
        r.setReply(reply.trim());
        r.setReplyTime(LocalDateTime.now());
        r.setUpdateTime(LocalDateTime.now());
        reviewMapper.updateById(r);
        return r;
    }

    public List<Map<String, Object>> mine(Long userId) {
        Member m = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getUserId, userId).last("limit 1"));
        if (m == null) return Collections.emptyList();
        Map<Long, String> coachNames = memberService.coachNameMap();
        List<Map<String, Object>> out = new ArrayList<>();
        for (CoachReview r : reviewMapper.selectList(new LambdaQueryWrapper<CoachReview>()
                .eq(CoachReview::getMemberId, m.getId()).orderByDesc(CoachReview::getCreateTime))) {
            out.add(mapOf(r, coachNames));
        }
        return out;
    }

    /** 教练评分汇总，门户教练卡片展示 */
    public Map<Long, Map<String, Object>> summary() {
        Map<Long, Map<String, Object>> map = new LinkedHashMap<>();
        for (CoachReview r : reviewMapper.selectList(null)) {
            Map<String, Object> s = map.computeIfAbsent(r.getCoachId(), k -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("count", 0);
                m.put("total", 0);
                return m;
            });
            s.put("count", (int) s.get("count") + 1);
            s.put("total", (int) s.get("total") + r.getScore());
        }
        for (Map.Entry<Long, Map<String, Object>> e : map.entrySet()) {
            int count = (int) e.getValue().get("count");
            int total = (int) e.getValue().get("total");
            e.getValue().put("avg", count == 0 ? 0 : Math.round(total * 10.0 / count) / 10.0);
        }
        return map;
    }

    private Map<String, Object> mapOf(CoachReview r, Map<Long, String> coachNames) {
        Member m = memberMapper.selectById(r.getMemberId());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", r.getId());
        out.put("memberId", r.getMemberId());
        out.put("memberName", m == null ? "-" : m.getName());
        out.put("avatar", m == null ? null : m.getAvatar());
        out.put("goal", m == null ? null : m.getGoal());
        out.put("coachId", r.getCoachId());
        out.put("coachName", coachNames.getOrDefault(r.getCoachId(), "-"));
        out.put("bookingId", r.getBookingId());
        out.put("score", r.getScore());
        out.put("content", r.getContent());
        out.put("reply", r.getReply());
        out.put("replyTime", r.getReplyTime());
        out.put("createTime", r.getCreateTime());
        return out;
    }
}
