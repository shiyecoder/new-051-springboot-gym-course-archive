package com.gym.fit.controller;

import com.gym.fit.common.PageResult;
import com.gym.fit.common.Result;
import com.gym.fit.common.UserContext;
import com.gym.fit.config.OpLog;
import com.gym.fit.entity.CoachSchedule;
import com.gym.fit.service.ScheduleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 教练档期（需求文档 3.2 按教练档期选时段） */
@RestController
@RequestMapping("/api/schedule")
public class ScheduleController {

    @Autowired private ScheduleService scheduleService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) Long coachId,
                                                        @RequestParam(required = false) String startDate,
                                                        @RequestParam(required = false) String endDate) {
        if ("coach".equals(UserContext.role())) coachId = UserContext.id();
        return Result.ok(scheduleService.page(page, size, coachId, startDate, endDate));
    }

    @GetMapping("/week")
    public Result<List<Map<String, Object>>> week(@RequestParam Long coachId,
                                                  @RequestParam(required = false) String startDate,
                                                  @RequestParam(defaultValue = "7") int days) {
        return Result.ok(scheduleService.week(coachId, startDate, days));
    }

    @GetMapping("/available")
    public Result<List<Map<String, Object>>> available(@RequestParam Long coachId) {
        return Result.ok(scheduleService.available(coachId));
    }

    @PostMapping("/batch")
    @OpLog(module = "教练排期", action = "批量排班")
    public Result<Map<String, Object>> batch(@RequestBody Map<String, Object> body) {
        Long coachId = body.get("coachId") == null ? UserContext.id() : Long.valueOf(body.get("coachId").toString());
        String startDate = body.get("startDate") == null ? null : body.get("startDate").toString();
        int days = body.get("days") == null ? 7 : Integer.parseInt(body.get("days").toString());
        @SuppressWarnings("unchecked")
        List<String> slots = (List<String>) body.get("slots");
        int created = scheduleService.batch(coachId, startDate, days, slots);
        return Result.ok(Map.of("created", created));
    }

    @PostMapping
    @OpLog(module = "教练排期", action = "新增档期")
    public Result<CoachSchedule> add(@RequestBody CoachSchedule s) {
        if (s.getCoachId() == null) s.setCoachId(UserContext.id());
        s.setId(null);
        return Result.ok(scheduleService.save(s));
    }

    @PutMapping("/{id}")
    @OpLog(module = "教练排期", action = "修改档期")
    public Result<CoachSchedule> update(@PathVariable Long id, @RequestBody CoachSchedule s) {
        s.setId(id);
        return Result.ok(scheduleService.save(s));
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "教练排期", action = "删除档期")
    public Result<Void> remove(@PathVariable Long id) {
        scheduleService.remove(id);
        return Result.ok();
    }
}
