package com.gym.fit.controller;

import com.gym.fit.common.PageResult;
import com.gym.fit.common.Result;
import com.gym.fit.common.UserContext;
import com.gym.fit.config.OpLog;
import com.gym.fit.entity.CoachReview;
import com.gym.fit.service.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 课程评价（需求文档 1.3 会员评价教练） */
@RestController
@RequestMapping("/api/review")
public class ReviewController {

    @Autowired private ReviewService reviewService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) Long coachId,
                                                        @RequestParam(required = false) Integer score,
                                                        @RequestParam(required = false) String keyword) {
        return Result.ok(reviewService.page(page, size, coachId, score, keyword));
    }

    @GetMapping("/mine")
    public Result<List<Map<String, Object>>> mine() {
        return Result.ok(reviewService.mine(UserContext.id()));
    }

    @GetMapping("/summary")
    public Result<Map<Long, Map<String, Object>>> summary() {
        return Result.ok(reviewService.summary());
    }

    @PostMapping
    @OpLog(module = "课程评价", action = "会员评价教练")
    public Result<CoachReview> add(@RequestBody Map<String, Object> body) {
        Long coachId = body.get("coachId") == null ? null : Long.valueOf(body.get("coachId").toString());
        Integer score = body.get("score") == null ? null : Integer.valueOf(body.get("score").toString());
        Long bookingId = body.get("bookingId") == null ? null : Long.valueOf(body.get("bookingId").toString());
        return Result.ok(reviewService.add(coachId, score, String.valueOf(body.getOrDefault("content", "")), bookingId));
    }

    @PutMapping("/{id}/reply")
    @OpLog(module = "课程评价", action = "回复评价")
    public Result<CoachReview> reply(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return Result.ok(reviewService.reply(id, body.get("reply")));
    }
}
