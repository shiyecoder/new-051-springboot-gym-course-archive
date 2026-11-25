package com.gym.fit.controller;

import com.gym.fit.common.Result;
import com.gym.fit.service.StatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 统计看板与工作台 */
@RestController
@RequestMapping("/api/stat")
public class StatController {

    @Autowired private StatService statService;

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(statService.dashboard());
    }

    @GetMapping("/workbench")
    public Result<Map<String, Object>> workbench() {
        return Result.ok(statService.workbench());
    }

    @GetMapping("/member-home")
    public Result<Map<String, Object>> memberHome() {
        return Result.ok(statService.memberHome());
    }
}
