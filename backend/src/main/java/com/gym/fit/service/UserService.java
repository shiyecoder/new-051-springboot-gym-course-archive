package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gym.fit.common.BizException;
import com.gym.fit.common.PageResult;
import com.gym.fit.entity.*;
import com.gym.fit.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/** 账号管理：店长维护教练与会员账号（需求文档 3.3 教练管理） */
@Service
public class UserService {

    @Autowired private SysUserMapper userMapper;
    @Autowired private MemberMapper memberMapper;
    @Autowired private CoachScheduleMapper scheduleMapper;
    @Autowired private PasswordEncoder encoder;

    public PageResult<Map<String, Object>> page(long page, long size, String keyword, String roleCode, Integer status) {
        LambdaQueryWrapper<SysUser> q = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String k = keyword.trim();
            q.and(w -> w.like(SysUser::getUsername, k).or().like(SysUser::getRealName, k).or().like(SysUser::getPhone, k));
        }
        if (roleCode != null && !roleCode.isEmpty()) q.eq(SysUser::getRoleCode, roleCode);
        if (status != null) q.eq(SysUser::getStatus, status);
        q.orderByAsc(SysUser::getRoleCode).orderByAsc(SysUser::getId);

        Page<SysUser> p = userMapper.selectPage(new Page<>(page, size), q);
        Map<Long, Integer> sessionStat = new HashMap<>();
        List<Map<String, Object>> records = new ArrayList<>();
        for (SysUser u : p.getRecords()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", u.getId());
            r.put("username", u.getUsername());
            r.put("realName", u.getRealName());
            r.put("phone", u.getPhone());
            r.put("avatar", u.getAvatar());
            r.put("roleCode", u.getRoleCode());
            r.put("roleName", roleName(u.getRoleCode()));
            r.put("status", u.getStatus());
            r.put("lastLoginAt", u.getLastLoginAt());
            r.put("createTime", u.getCreateTime());
            if ("coach".equals(u.getRoleCode())) {
                Long cnt = scheduleMapper.selectCount(new LambdaQueryWrapper<CoachSchedule>()
                        .eq(CoachSchedule::getCoachId, u.getId())
                        .eq(CoachSchedule::getBooked, 1));
                sessionStat.put(u.getId(), cnt == null ? 0 : cnt.intValue());
                r.put("finishedSessions", sessionStat.get(u.getId()));
            }
            records.add(r);
        }
        return PageResult.of(records, p.getTotal(), page, size);
    }

    /** 教练下拉：店长分配责任教练、门户选教练都用它 */
    public List<Map<String, Object>> coaches() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (SysUser u : userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRoleCode, "coach").eq(SysUser::getStatus, 1).orderByAsc(SysUser::getId))) {
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("id", u.getId());
            o.put("name", u.getRealName());
            o.put("avatar", u.getAvatar());
            o.put("phone", u.getPhone());
            list.add(o);
        }
        return list;
    }

    @Transactional
    public SysUser save(SysUser u, String rawPassword) {
        if (u.getUsername() == null || u.getUsername().trim().isEmpty()) throw new BizException(400, "请填写登录账号");
        if (u.getId() == null) {
            Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, u.getUsername()));
            if (exists != null && exists > 0) throw new BizException(400, "该账号已存在");
            String pwd = rawPassword == null || rawPassword.isEmpty() ? "123456" : rawPassword;
            u.setPassword(encoder.encode(pwd));
            if (u.getStatus() == null) u.setStatus(1);
            if (u.getAvatar() == null) u.setAvatar("/uploads/seed/avatar/08.jpg");
            u.setCreateTime(LocalDateTime.now());
            u.setUpdateTime(LocalDateTime.now());
            userMapper.insert(u);
        } else {
            SysUser db = userMapper.selectById(u.getId());
            if (db == null) throw new BizException(404, "账号不存在");
            db.setRealName(u.getRealName());
            db.setPhone(u.getPhone());
            db.setRoleCode(u.getRoleCode());
            db.setStatus(u.getStatus());
            if (u.getAvatar() != null) db.setAvatar(u.getAvatar());
            if (rawPassword != null && !rawPassword.isEmpty()) db.setPassword(encoder.encode(rawPassword));
            db.setUpdateTime(LocalDateTime.now());
            userMapper.updateById(db);
            u = db;
        }
        return u;
    }

    public String resetPassword(Long id) {
        SysUser u = userMapper.selectById(id);
        if (u == null) throw new BizException(404, "账号不存在");
        u.setPassword(encoder.encode("123456"));
        u.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(u);
        return "123456";
    }

    @Transactional
    public void remove(Long id) {
        SysUser u = userMapper.selectById(id);
        if (u == null) return;
        if ("manager".equals(u.getRoleCode())) throw new BizException(400, "店长账号不可删除");
        if ("coach".equals(u.getRoleCode())) {
            Long booked = scheduleMapper.selectCount(new LambdaQueryWrapper<CoachSchedule>()
                    .eq(CoachSchedule::getCoachId, id).eq(CoachSchedule::getBooked, 1));
            if (booked != null && booked > 0) throw new BizException(400, "该教练还有未完成的课程，请先转课");
        }
        userMapper.deleteById(id);
        Member m = memberMapper.selectOne(new LambdaQueryWrapper<Member>().eq(Member::getUserId, id).last("limit 1"));
        if (m != null) {
            m.setUserId(null);
            memberMapper.updateById(m);
        }
    }

    public static String roleName(String code) {
        if ("manager".equals(code)) return "店长";
        if ("coach".equals(code)) return "私教";
        if ("member".equals(code)) return "会员";
        return code;
    }
}
