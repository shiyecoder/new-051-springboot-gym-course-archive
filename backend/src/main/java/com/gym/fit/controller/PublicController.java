package com.gym.fit.controller;

import com.gym.fit.common.PageResult;
import com.gym.fit.common.Result;
import com.gym.fit.entity.SysNotice;
import com.gym.fit.service.NoticeService;
import com.gym.fit.service.PublicService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 门户公开接口（免登录，前端首页/教练/课包/公告用） */
@RestController
@RequestMapping("/api/public")
public class PublicController {

    @Autowired private PublicService publicService;
    @Autowired private NoticeService noticeService;

    @GetMapping("/home")
    public Result<Map<String, Object>> home() {
        return Result.ok(publicService.home());
    }

    @GetMapping("/coaches")
    public Result<List<Map<String, Object>>> coaches() {
        return Result.ok(publicService.coaches());
    }

    @GetMapping("/coach/{id}")
    public Result<Map<String, Object>> coach(@PathVariable Long id) {
        return Result.ok(publicService.coachDetail(id));
    }

    @GetMapping("/products")
    public Result<List<Map<String, Object>>> products() {
        return Result.ok(publicService.products());
    }

    @GetMapping("/reviews")
    public Result<List<Map<String, Object>>> reviews(@RequestParam(required = false) Long coachId,
                                                     @RequestParam(defaultValue = "6") int limit) {
        return Result.ok(publicService.reviews(coachId, limit));
    }

    @GetMapping("/notices")
    public Result<PageResult<SysNotice>> notices(@RequestParam(defaultValue = "1") long page,
                                                 @RequestParam(defaultValue = "10") long size) {
        return Result.ok(noticeService.page(page, size, 1, null));
    }

    @GetMapping("/notice/{id}")
    public Result<SysNotice> notice(@PathVariable Long id) {
        return Result.ok(noticeService.detail(id));
    }
}
