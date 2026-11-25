package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gym.fit.common.BizException;
import com.gym.fit.common.PageResult;
import com.gym.fit.common.UserContext;
import com.gym.fit.entity.*;
import com.gym.fit.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** 会员档案：建档、查询、门店/教练视角的会员数据 */
@Service
public class MemberService {

    @Autowired private MemberMapper memberMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private BodyTestMapper bodyTestMapper;
    @Autowired private CoursePackageMapper packageMapper;
    @Autowired private BookingMapper bookingMapper;

    public PageResult<Map<String, Object>> page(long page, long size, String keyword, String goal,
                                                Integer status, Long coachId) {
        LambdaQueryWrapper<Member> q = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String k = keyword.trim();
            q.and(w -> w.like(Member::getName, k).or().like(Member::getPhone, k).or().like(Member::getMemberNo, k));
        }
        if (goal != null && !goal.isEmpty()) q.eq(Member::getGoal, goal);
        if (status != null) q.eq(Member::getStatus, status);
        if (coachId != null) q.eq(Member::getCoachId, coachId);
        q.orderByDesc(Member::getJoinDate).orderByDesc(Member::getId);

        Page<Member> p = memberMapper.selectPage(new Page<>(page, size), q);
        Map<Long, String> coachNames = coachNameMap();
        List<Map<String, Object>> records = new ArrayList<>();
        for (Member m : p.getRecords()) {
            Map<String, Object> r = baseMap(m, coachNames);
            // 最近一次体测与在用课包节数，列表页直接看出来
            BodyTest last = bodyTestMapper.selectOne(new LambdaQueryWrapper<BodyTest>()
                    .eq(BodyTest::getMemberId, m.getId())
                    .orderByDesc(BodyTest::getTestDate).last("limit 1"));
            if (last != null) {
                r.put("lastTestDate", last.getTestDate());
                r.put("lastWeight", last.getWeight());
                r.put("lastBodyFat", last.getBodyFat());
            }
            CoursePackage pk = packageMapper.selectOne(new LambdaQueryWrapper<CoursePackage>()
                    .eq(CoursePackage::getMemberId, m.getId()).eq(CoursePackage::getStatus, 1)
                    .orderByDesc(CoursePackage::getExpireDate).last("limit 1"));
            r.put("remainSessions", pk == null ? 0 : pk.getTotalSessions() - pk.getUsedSessions());
            records.add(r);
        }
        return PageResult.of(records, p.getTotal(), page, size);
    }

    public Map<String, Object> detail(Long id) {
        Member m = memberMapper.selectById(id);
        if (m == null) throw new BizException(404, "会员不存在");
        Map<String, Object> r = baseMap(m, coachNameMap());
        List<BodyTest> tests = bodyTestMapper.selectList(new LambdaQueryWrapper<BodyTest>()
                .eq(BodyTest::getMemberId, id).orderByDesc(BodyTest::getTestDate));
        r.put("bodyTests", tests);
        List<CoursePackage> pkgs = packageMapper.selectList(new LambdaQueryWrapper<CoursePackage>()
                .eq(CoursePackage::getMemberId, id).orderByDesc(CoursePackage::getCreateTime));
        r.put("packages", pkgs);
        Long total = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getMemberId, id).eq(Booking::getStatus, 1));
        r.put("finishedCount", total == null ? 0 : total);
        return r;
    }

    @Transactional
    public Member save(Member m) {
        if (m.getName() == null || m.getName().trim().isEmpty()) throw new BizException(400, "请填写会员姓名");
        if (m.getId() == null) {
            Member same = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                    .eq(Member::getPhone, m.getPhone()).last("limit 1"));
            if (same != null) throw new BizException(400, "该手机号已建档");
            long count = memberMapper.selectCount(null);
            m.setMemberNo("M" + LocalDate.now().getYear() + String.format("%04d", (int) count + 1));
            if (m.getJoinDate() == null) m.setJoinDate(LocalDate.now());
            if (m.getStatus() == null) m.setStatus(1);
            if (m.getGender() == null) m.setGender(1);
            if (m.getAvatar() == null) m.setAvatar("/uploads/seed/avatar/08.jpg");
            m.setCreateTime(LocalDateTime.now());
            m.setUpdateTime(LocalDateTime.now());
            memberMapper.insert(m);
        } else {
            m.setUpdateTime(LocalDateTime.now());
            memberMapper.updateById(m);
        }
        return m;
    }

    public void remove(Long id) {
        memberMapper.deleteById(id);
    }

    /** 会员本人档案（门户端 我的档案） */
    public Map<String, Object> mine() {
        Long uid = UserContext.id();
        Member m = memberMapper.selectOne(new LambdaQueryWrapper<Member>().eq(Member::getUserId, uid).last("limit 1"));
        if (m == null) throw new BizException(404, "未找到对应的会员档案，请联系店长建档");
        return detail(m.getId());
    }

    /** 下拉选项：会员与教练 */
    public List<Map<String, Object>> options() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Member m : memberMapper.selectList(new LambdaQueryWrapper<Member>()
                .eq(Member::getStatus, 1).orderByAsc(Member::getId))) {
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("id", m.getId());
            o.put("name", m.getName());
            o.put("memberNo", m.getMemberNo());
            o.put("goal", m.getGoal());
            o.put("coachId", m.getCoachId());
            list.add(o);
        }
        return list;
    }

    public Map<Long, String> coachNameMap() {
        Map<Long, String> map = new LinkedHashMap<>();
        for (SysUser u : userMapper.selectList(new LambdaQueryWrapper<SysUser>().eq(SysUser::getRoleCode, "coach"))) {
            map.put(u.getId(), u.getRealName());
        }
        return map;
    }

    private Map<String, Object> baseMap(Member m, Map<Long, String> coachNames) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", m.getId());
        r.put("memberNo", m.getMemberNo());
        r.put("name", m.getName());
        r.put("phone", m.getPhone());
        r.put("gender", m.getGender());
        r.put("height", m.getHeight());
        r.put("goal", m.getGoal());
        r.put("avatar", m.getAvatar());
        r.put("joinDate", m.getJoinDate());
        r.put("coachId", m.getCoachId());
        r.put("coachName", m.getCoachId() == null ? "-" : coachNames.getOrDefault(m.getCoachId(), "-"));
        r.put("status", m.getStatus());
        r.put("remark", m.getRemark());
        r.put("createTime", m.getCreateTime());
        return r;
    }
}
