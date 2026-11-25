package com.gym.fit.controller;

import com.gym.fit.common.Result;
import com.gym.fit.service.DictService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 字典（需求文档 5.2 GET /api/dict/{type}） */
@RestController
@RequestMapping("/api/dict")
public class DictController {

    @Autowired private DictService dictService;

    @GetMapping("/all")
    public Result<Map<String, Object>> all() {
        return Result.ok(dictService.all());
    }

    @GetMapping("/{type}")
    public Result<List<Map<String, Object>>> one(@PathVariable String type) {
        return Result.ok(dictService.one(type));
    }
}
