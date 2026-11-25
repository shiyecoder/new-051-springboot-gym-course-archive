package com.gym.fit.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gym.fit.common.PageResult;
import com.gym.fit.common.Result;
import com.gym.fit.entity.SysOperationLog;
import com.gym.fit.mapper.SysOperationLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 操作日志（需求文档 6：关键写操作入 sys_operation_log） */
@RestController
@RequestMapping("/api/log")
public class LogController {

    @Autowired private SysOperationLogMapper logMapper;

    @GetMapping("/list")
    public Result<PageResult<SysOperationLog>> list(@RequestParam(defaultValue = "1") long page,
                                                    @RequestParam(defaultValue = "10") long size,
                                                    @RequestParam(required = false) String keyword,
                                                    @RequestParam(required = false) String module) {
        LambdaQueryWrapper<SysOperationLog> q = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String k = keyword.trim();
            q.and(w -> w.like(SysOperationLog::getAction, k).or().like(SysOperationLog::getOperatorName, k));
        }
        if (module != null && !module.isEmpty()) q.eq(SysOperationLog::getModule, module);
        q.orderByDesc(SysOperationLog::getCreateTime);
        Page<SysOperationLog> p = logMapper.selectPage(new Page<>(page, size), q);
        return Result.ok(PageResult.of(p));
    }
}
