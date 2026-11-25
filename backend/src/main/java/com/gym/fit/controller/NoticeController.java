package com.gym.fit.controller;

import com.gym.fit.common.PageResult;
import com.gym.fit.common.Result;
import com.gym.fit.common.UserContext;
import com.gym.fit.config.OpLog;
import com.gym.fit.entity.SysNotice;
import com.gym.fit.service.NoticeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 公告（需求文档 5.2 /api/notice/list） */
@RestController
@RequestMapping("/api/notice")
public class NoticeController {

    @Autowired private NoticeService noticeService;

    @GetMapping("/list")
    public Result<PageResult<SysNotice>> list(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) Integer status,
                                              @RequestParam(required = false) String keyword) {
        return Result.ok(noticeService.page(page, size, status, keyword));
    }

    @GetMapping("/latest")
    public Result<List<SysNotice>> latest(@RequestParam(required = false) String role,
                                          @RequestParam(defaultValue = "5") int limit) {
        return Result.ok(noticeService.latest(role, limit));
    }

    @GetMapping("/{id}")
    public Result<SysNotice> detail(@PathVariable Long id) {
        return Result.ok(noticeService.detail(id));
    }

    @PostMapping
    @OpLog(module = "公告管理", action = "新增公告")
    public Result<SysNotice> add(@RequestBody SysNotice n) {
        UserContext.requireRole("manager");
        n.setId(null);
        n.setCreateBy(UserContext.id());
        return Result.ok(noticeService.save(n));
    }

    @PutMapping("/{id}")
    @OpLog(module = "公告管理", action = "修改公告")
    public Result<SysNotice> update(@PathVariable Long id, @RequestBody SysNotice n) {
        UserContext.requireRole("manager");
        n.setId(id);
        return Result.ok(noticeService.save(n));
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "公告管理", action = "删除公告")
    public Result<Void> remove(@PathVariable Long id) {
        UserContext.requireRole("manager");
        noticeService.remove(id);
        return Result.ok();
    }
}
