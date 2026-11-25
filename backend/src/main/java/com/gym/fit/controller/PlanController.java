package com.gym.fit.controller;

import com.gym.fit.common.PageResult;
import com.gym.fit.common.Result;
import com.gym.fit.common.UserContext;
import com.gym.fit.config.OpLog;
import com.gym.fit.entity.PlanExecute;
import com.gym.fit.entity.TrainingPlan;
import com.gym.fit.service.PlanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 训练计划（需求文档 3.3 / 5.3 POST /api/plan） */
@RestController
@RequestMapping("/api/plan")
public class PlanController {

    @Autowired private PlanService planService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) Long memberId,
                                                        @RequestParam(required = false) Long coachId,
                                                        @RequestParam(required = false) Integer status) {
        return Result.ok(planService.page(page, size, memberId, coachId, status));
    }

    @GetMapping("/mine")
    public Result<List<Map<String, Object>>> mine() {
        return Result.ok(planService.mine(UserContext.id()));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(planService.detail(id));
    }

    @PostMapping
    @OpLog(module = "训练计划", action = "制定训练计划")
    public Result<TrainingPlan> add(@RequestBody TrainingPlan tp) {
        UserContext.requireRole("manager", "coach");
        tp.setId(null);
        return Result.ok(planService.save(tp));
    }

    @PutMapping("/{id}")
    @OpLog(module = "训练计划", action = "调整训练计划")
    public Result<TrainingPlan> update(@PathVariable Long id, @RequestBody TrainingPlan tp) {
        UserContext.requireRole("manager", "coach");
        tp.setId(id);
        return Result.ok(planService.save(tp));
    }

    @PostMapping("/{id}/execute")
    @OpLog(module = "训练计划", action = "记录计划执行")
    public Result<PlanExecute> execute(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Integer weekNo = body.get("weekNo") == null ? 1 : Integer.valueOf(body.get("weekNo").toString());
        Integer completion = body.get("completion") == null ? 100 : Integer.valueOf(body.get("completion").toString());
        String items = body.get("doneItems") == null ? "" : body.get("doneItems").toString();
        String note = body.get("coachNote") == null ? null : body.get("coachNote").toString();
        return Result.ok(planService.execute(id, weekNo, items, completion, note));
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "训练计划", action = "删除训练计划")
    public Result<Void> remove(@PathVariable Long id) {
        planService.remove(id);
        return Result.ok();
    }
}
