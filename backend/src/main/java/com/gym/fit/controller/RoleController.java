package com.gym.fit.controller;

import com.gym.fit.common.Result;
import com.gym.fit.common.UserContext;
import com.gym.fit.config.OpLog;
import com.gym.fit.entity.SysRole;
import com.gym.fit.mapper.SysRoleMapper;
import com.gym.fit.service.MenuService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 角色与分配菜单（需求文档硬性要求 8） */
@RestController
@RequestMapping("/api/role")
public class RoleController {

    @Autowired private SysRoleMapper roleMapper;
    @Autowired private MenuService menuService;

    @GetMapping("/list")
    public Result<List<SysRole>> list() {
        return Result.ok(roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId)));
    }

    @GetMapping("/menu-tree")
    public Result<List<Map<String, Object>>> menuTree() {
        return Result.ok(menuService.assignTree());
    }

    @GetMapping("/{id}/menus")
    public Result<Map<String, Object>> roleMenus(@PathVariable Long id) {
        SysRole r = roleMapper.selectById(id);
        return Result.ok(Map.of("roleCode", r.getCode(), "menuIds", menuService.menuIdsOfRole(r.getCode())));
    }

    @PutMapping("/{id}/menus")
    @OpLog(module = "角色管理", action = "为角色分配菜单")
    public Result<Void> assign(@PathVariable Long id, @RequestBody Map<String, List<Long>> body) {
        UserContext.requireRole("manager");
        SysRole r = roleMapper.selectById(id);
        menuService.assign(r.getCode(), body.get("menuIds"));
        return Result.ok();
    }

    @PostMapping
    @OpLog(module = "角色管理", action = "新增角色")
    public Result<SysRole> add(@RequestBody SysRole r) {
        UserContext.requireRole("manager");
        r.setId(null);
        if (r.getPermissions() == null) r.setPermissions("[]");
        roleMapper.insert(r);
        return Result.ok(r);
    }

    @PutMapping("/{id}")
    @OpLog(module = "角色管理", action = "修改角色")
    public Result<SysRole> update(@PathVariable Long id, @RequestBody SysRole r) {
        UserContext.requireRole("manager");
        r.setId(id);
        roleMapper.updateById(r);
        return Result.ok(r);
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "角色管理", action = "删除角色")
    public Result<Void> remove(@PathVariable Long id) {
        UserContext.requireRole("manager");
        roleMapper.deleteById(id);
        return Result.ok();
    }
}
