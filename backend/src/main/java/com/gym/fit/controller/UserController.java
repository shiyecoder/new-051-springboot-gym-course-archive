package com.gym.fit.controller;

import com.gym.fit.common.PageResult;
import com.gym.fit.common.Result;
import com.gym.fit.common.UserContext;
import com.gym.fit.config.OpLog;
import com.gym.fit.entity.SysUser;
import com.gym.fit.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 账号管理：教练与会员账号（需求文档 3.3 教练管理） */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired private UserService userService;

    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> list(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) String roleCode,
                                                        @RequestParam(required = false) Integer status) {
        return Result.ok(userService.page(page, size, keyword, roleCode, status));
    }

    @GetMapping("/coaches")
    public Result<List<Map<String, Object>>> coaches() {
        return Result.ok(userService.coaches());
    }

    @PostMapping
    @OpLog(module = "账号管理", action = "新增账号")
    public Result<SysUser> add(@RequestBody Map<String, Object> body) {
        UserContext.requireRole("manager");
        SysUser u = new SysUser();
        u.setUsername(str(body.get("username")));
        u.setRealName(str(body.get("realName")));
        u.setPhone(str(body.get("phone")));
        u.setRoleCode(body.get("roleCode") == null ? "coach" : str(body.get("roleCode")));
        u.setAvatar(body.get("avatar") == null ? null : str(body.get("avatar")));
        u.setStatus(body.get("status") == null ? 1 : Integer.valueOf(body.get("status").toString()));
        return Result.ok(userService.save(u, body.get("password") == null ? null : str(body.get("password"))));
    }

    @PutMapping("/{id}")
    @OpLog(module = "账号管理", action = "修改账号")
    public Result<SysUser> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        UserContext.requireRole("manager");
        SysUser u = new SysUser();
        u.setId(id);
        u.setRealName(str(body.get("realName")));
        u.setPhone(str(body.get("phone")));
        u.setRoleCode(body.get("roleCode") == null ? "coach" : str(body.get("roleCode")));
        u.setAvatar(body.get("avatar") == null ? null : str(body.get("avatar")));
        u.setStatus(body.get("status") == null ? 1 : Integer.valueOf(body.get("status").toString()));
        return Result.ok(userService.save(u, body.get("password") == null ? null : str(body.get("password"))));
    }

    @PutMapping("/{id}/reset-password")
    @OpLog(module = "账号管理", action = "重置密码")
    public Result<Map<String, String>> reset(@PathVariable Long id) {
        UserContext.requireRole("manager");
        return Result.ok(Map.of("password", userService.resetPassword(id)));
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "账号管理", action = "删除账号")
    public Result<Void> remove(@PathVariable Long id) {
        UserContext.requireRole("manager");
        userService.remove(id);
        return Result.ok();
    }

    private String str(Object o) { return o == null ? null : o.toString(); }
}
