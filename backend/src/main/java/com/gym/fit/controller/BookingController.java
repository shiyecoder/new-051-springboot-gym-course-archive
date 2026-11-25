package com.gym.fit.controller;

import com.gym.fit.common.PageResult;
import com.gym.fit.common.Result;
import com.gym.fit.common.UserContext;
import com.gym.fit.config.OpLog;
import com.gym.fit.entity.Booking;
import com.gym.fit.service.BookingService;
import com.gym.fit.service.ScheduleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** 约课与消课（需求文档 3.2 / 5.3） */
@RestController
@RequestMapping("/api/booking")
public class BookingController {

    @Autowired private BookingService bookingService;
    @Autowired private ScheduleService scheduleService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) Long coachId,
                                                        @RequestParam(required = false) Long memberId,
                                                        @RequestParam(required = false) String startDate,
                                                        @RequestParam(required = false) String endDate,
                                                        @RequestParam(required = false) String keyword) {
        return Result.ok(bookingService.page(page, size, status, coachId, memberId, startDate, endDate, keyword));
    }

    @GetMapping("/mine")
    public Result<List<Map<String, Object>>> mine() {
        return Result.ok(bookingService.mine(UserContext.id()));
    }

    @GetMapping("/today")
    public Result<List<Map<String, Object>>> today() {
        return Result.ok(bookingService.todayOfCoach(UserContext.id()));
    }

    /** 可约时段：会员端选教练后拉取未来 7 天空闲档期 */
    @GetMapping("/slots")
    public Result<List<Map<String, Object>>> slots(@RequestParam Long coachId) {
        return Result.ok(scheduleService.available(coachId));
    }

    @PostMapping
    @OpLog(module = "约课记录", action = "会员约课")
    public Result<Booking> create(@RequestBody Map<String, Object> body) {
        Long packageId = body.get("packageId") == null ? null : Long.valueOf(body.get("packageId").toString());
        Long memberId = body.get("memberId") == null ? null : Long.valueOf(body.get("memberId").toString());
        String time = body.get("classTime") == null ? null : body.get("classTime").toString().replace("T", " ");
        if (time != null && time.length() == 16) time = time + ":00";
        return Result.ok(bookingService.create(packageId, time == null ? null : LocalDateTime.parse(time.replace(" ", "T")), memberId));
    }

    @PutMapping("/{id}/cancel")
    @OpLog(module = "约课记录", action = "取消约课")
    public Result<Map<String, Object>> cancel(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        return Result.ok(bookingService.cancel(id, body == null ? "会员取消" : body.getOrDefault("reason", "会员取消")));
    }

    @PutMapping("/{id}/finish")
    @OpLog(module = "约课记录", action = "确认消课")
    public Result<Map<String, Object>> finish(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        UserContext.requireRole("manager", "coach");
        return Result.ok(bookingService.finish(id, body == null ? null : body.get("coachNote")));
    }
}
