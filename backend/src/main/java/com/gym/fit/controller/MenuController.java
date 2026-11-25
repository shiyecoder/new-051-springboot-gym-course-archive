package com.gym.fit.controller;

import com.gym.fit.common.Result;
import com.gym.fit.common.UserContext;
import com.gym.fit.config.OpLog;
import com.gym.fit.entity.SysMenu;
import com.gym.fit.service.MenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 菜单管理与动态路由（菜单管理自身 visible=0，不在侧边栏出现） */
@RestController
@RequestMapping("/api/menu")
public class MenuController {

    @Autowired private MenuService menuService;

    @GetMapping("/tree")
    public Result<List<Map<String, Object>>> tree() {
        return Result.ok(menuService.tree());
    }

    @GetMapping("/routes")
    public Result<List<Map<String, Object>>> routes() {
        return Result.ok(menuService.routes(UserContext.role()));
    }

    @PostMapping
    @OpLog(module = "菜单管理", action = "新增菜单")
    public Result<SysMenu> add(@RequestBody SysMenu m) {
        UserContext.requireRole("manager");
        m.setId(null);
        return Result.ok(menuService.save(m));
    }

    @PutMapping("/{id}")
    @OpLog(module = "菜单管理", action = "修改菜单")
    public Result<SysMenu> update(@PathVariable Long id, @RequestBody SysMenu m) {
        UserContext.requireRole("manager");
        m.setId(id);
        return Result.ok(menuService.save(m));
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "菜单管理", action = "删除菜单")
    public Result<Void> remove(@PathVariable Long id) {
        UserContext.requireRole("manager");
        menuService.remove(id);
        return Result.ok();
    }
}
