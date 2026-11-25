package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gym.fit.common.BizException;
import com.gym.fit.common.LoginUser;
import com.gym.fit.common.UserContext;
import com.gym.fit.config.JwtUtil;
import com.gym.fit.entity.*;
import com.gym.fit.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 认证与账号：登录、注册、资料、改密。
 * 密码统一 BCrypt，令牌 JWT（需求文档 2.1 / 五.5.1）。
 */
@Service
public class AuthService {

    @Autowired private SysUserMapper userMapper;
    @Autowired private SysRoleMapper roleMapper;
    @Autowired private SysMenuMapper menuMapper;
    @Autowired private SysRoleMenuMapper roleMenuMapper;
    @Autowired private MemberMapper memberMapper;
    @Autowired private PasswordEncoder encoder;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private MenuService menuService;

    /** 登录：账号或手机号都可以，返回 token + 用户资料 + 权限点 + 菜单树 */
    public Map<String, Object> login(String username, String password) {
        if (username == null || password == null) throw new BizException(400, "请输入账号与密码");
        SysUser u = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username.trim()).last("limit 1"));
        if (u == null) {
            u = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getPhone, username.trim()).last("limit 1"));
        }
        if (u == null || !encoder.matches(password, u.getPassword())) {
            throw new BizException(400, "账号或密码不正确");
        }
        if (u.getStatus() != null && u.getStatus() == 0) {
            throw new BizException(403, "账号已被禁用，请联系店长");
        }
        u.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(u);

        LoginUser lu = new LoginUser(u.getId(), u.getUsername(), u.getRealName(), u.getRoleCode());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", jwtUtil.create(lu));
        data.put("userInfo", profileMap(u));
        data.put("permissions", permissions(u.getRoleCode()));
        data.put("menus", menuService.routes(u.getRoleCode()));
        return data;
    }

    /** 会员自助注册：只允许注册 member 角色，同时建立会员档案 */
    @Transactional
    public Map<String, Object> register(Map<String, String> body) {
        String username = trim(body.get("username"));
        String password = trim(body.get("password"));
        String realName = trim(body.get("realName"));
        String phone = trim(body.get("phone"));
        if (username.isEmpty() || password.length() < 6) throw new BizException(400, "账号必填，密码至少 6 位");
        if (realName.isEmpty() || phone.isEmpty()) throw new BizException(400, "请填写姓名与手机号");
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (exists != null && exists > 0) throw new BizException(400, "该账号已被占用");
        Long phoneExists = memberMapper.selectCount(new LambdaQueryWrapper<Member>().eq(Member::getPhone, phone));
        if (phoneExists != null && phoneExists > 0) throw new BizException(400, "该手机号已建档，请直接登录");

        SysUser u = new SysUser();
        u.setUsername(username);
        u.setPassword(encoder.encode(password));
        u.setRealName(realName);
        u.setPhone(phone);
        u.setRoleCode("member");
        u.setStatus(1);
        u.setAvatar("/uploads/seed/avatar/08.jpg");
        u.setCreateTime(LocalDateTime.now());
        u.setUpdateTime(LocalDateTime.now());
        userMapper.insert(u);

        Member m = new Member();
        m.setMemberNo("M" + LocalDate.now().getYear() + String.format("%04d", u.getId()));
        m.setUserId(u.getId());
        m.setName(realName);
        m.setPhone(phone);
        m.setGender(1);
        m.setGoal("减脂");
        m.setAvatar(u.getAvatar());
        m.setJoinDate(LocalDate.now());
        m.setStatus(1);
        m.setCreateTime(LocalDateTime.now());
        m.setUpdateTime(LocalDateTime.now());
        memberMapper.insert(m);

        return login(username, password);
    }

    public Map<String, Object> profile(Long uid) {
        SysUser u = userMapper.selectById(uid);
        if (u == null) throw new BizException(404, "账号不存在");
        Map<String, Object> m = profileMap(u);
        m.put("permissions", permissions(u.getRoleCode()));
        m.put("menus", menuService.routes(u.getRoleCode()));
        return m;
    }

    @Transactional
    public void updateProfile(Long uid, Map<String, String> body) {
        SysUser u = userMapper.selectById(uid);
        if (u == null) throw new BizException(404, "账号不存在");
        if (body.containsKey("realName") && !trim(body.get("realName")).isEmpty()) u.setRealName(body.get("realName"));
        if (body.containsKey("phone")) u.setPhone(trim(body.get("phone")));
        if (body.containsKey("avatar")) u.setAvatar(body.get("avatar"));
        u.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(u);
        // 会员资料同步到会员档案，避免两处姓名/头像不一致
        Member m = memberMapper.selectOne(new LambdaQueryWrapper<Member>().eq(Member::getUserId, uid).last("limit 1"));
        if (m != null) {
            m.setName(u.getRealName());
            m.setPhone(u.getPhone());
            m.setAvatar(u.getAvatar());
            m.setUpdateTime(LocalDateTime.now());
            memberMapper.updateById(m);
        }
    }

    public void changePassword(Long uid, String oldPwd, String newPwd) {
        SysUser u = userMapper.selectById(uid);
        if (u == null) throw new BizException(404, "账号不存在");
        if (!encoder.matches(oldPwd == null ? "" : oldPwd, u.getPassword())) {
            throw new BizException(400, "原密码不正确");
        }
        if (newPwd == null || newPwd.length() < 6) throw new BizException(400, "新密码至少 6 位");
        u.setPassword(encoder.encode(newPwd));
        u.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(u);
    }

    /** 退出登录：JWT 无状态，前端清 token 即可；这里只做日志占位 */
    public void logout() {
        LoginUser u = UserContext.get();
        if (u != null) {
            SysUser db = userMapper.selectById(u.getId());
            if (db != null) {
                db.setUpdateTime(LocalDateTime.now());
                userMapper.updateById(db);
            }
        }
    }

    private Map<String, Object> profileMap(SysUser u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("realName", u.getRealName());
        m.put("phone", u.getPhone());
        m.put("avatar", u.getAvatar());
        m.put("roleCode", u.getRoleCode());
        m.put("status", u.getStatus());
        m.put("lastLoginAt", u.getLastLoginAt());
        m.put("createTime", u.getCreateTime());
        SysRole r = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, u.getRoleCode()).last("limit 1"));
        m.put("roleName", r == null ? u.getRoleCode() : r.getName());
        if ("member".equals(u.getRoleCode())) {
            Member mb = memberMapper.selectOne(new LambdaQueryWrapper<Member>().eq(Member::getUserId, u.getId()).last("limit 1"));
            if (mb != null) {
                m.put("memberId", mb.getId());
                m.put("memberNo", mb.getMemberNo());
                m.put("goal", mb.getGoal());
            }
        }
        return m;
    }

    /** 权限点：角色表里配的 JSON 数组；店长为 ["*"] */
    public List<String> permissions(String roleCode) {
        SysRole r = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, roleCode).last("limit 1"));
        if (r == null || r.getPermissions() == null) return Collections.emptyList();
        String p = r.getPermissions().trim();
        if (p.startsWith("[")) {
            List<String> list = new ArrayList<>();
            for (String s : p.substring(1, p.length() - 1).split(",")) {
                String v = s.trim().replace("\"", "");
                if (!v.isEmpty()) list.add(v);
            }
            return list;
        }
        return Collections.emptyList();
    }

    private String trim(String s) { return s == null ? "" : s.trim(); }
}
