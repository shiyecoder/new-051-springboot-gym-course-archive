package com.gym.fit.controller;

import com.gym.fit.common.PageResult;
import com.gym.fit.common.Result;
import com.gym.fit.config.OpLog;
import com.gym.fit.entity.BodyTest;
import com.gym.fit.service.BodyTestService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 体测档案：录入、列表、对比趋势（需求文档 3.1 / 5.3） */
@RestController
@RequestMapping("/api/body-test")
public class BodyTestController {

    @Autowired private BodyTestService bodyTestService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) Long memberId,
                                                        @RequestParam(required = false) Long coachId,
                                                        @RequestParam(required = false) String startDate,
                                                        @RequestParam(required = false) String endDate) {
        return Result.ok(bodyTestService.page(page, size, memberId, coachId, startDate, endDate));
    }

    @PostMapping
    @OpLog(module = "体测记录", action = "录入体测")
    public Result<BodyTest> add(@RequestBody BodyTest t) {
        return Result.ok(bodyTestService.add(t));
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "体测记录", action = "删除体测记录")
    public Result<Void> remove(@PathVariable Long id) {
        bodyTestService.remove(id);
        return Result.ok();
    }

    @GetMapping("/trend")
    public Result<Map<String, Object>> trend(@RequestParam Long memberId,
                                             @RequestParam(required = false) Integer months) {
        return Result.ok(bodyTestService.trend(memberId, months));
    }

    @GetMapping("/latest/{memberId}")
    public Result<BodyTest> latest(@PathVariable Long memberId) {
        return Result.ok(bodyTestService.latest(memberId));
    }
}
