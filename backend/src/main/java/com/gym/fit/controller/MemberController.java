package com.gym.fit.controller;

import com.gym.fit.common.PageResult;
import com.gym.fit.common.Result;
import com.gym.fit.common.UserContext;
import com.gym.fit.config.OpLog;
import com.gym.fit.entity.Member;
import com.gym.fit.service.MemberService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 会员档案（需求文档 3.1 / 5.3 POST /api/member） */
@RestController
@RequestMapping("/api/member")
public class MemberController {

    @Autowired private MemberService memberService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) String goal,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) Long coachId) {
        return Result.ok(memberService.page(page, size, keyword, goal, status, coachId));
    }

    @GetMapping("/options")
    public Result<List<Map<String, Object>>> options() {
        return Result.ok(memberService.options());
    }

    @GetMapping("/mine")
    public Result<Map<String, Object>> mine() {
        return Result.ok(memberService.mine());
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(memberService.detail(id));
    }

    @PostMapping
    @OpLog(module = "会员档案", action = "新增会员")
    public Result<Member> add(@RequestBody Member m) {
        UserContext.requireRole("manager");
        return Result.ok(memberService.save(m));
    }

    @PutMapping("/{id}")
    @OpLog(module = "会员档案", action = "修改会员资料")
    public Result<Member> update(@PathVariable Long id, @RequestBody Member m) {
        m.setId(id);
        return Result.ok(memberService.save(m));
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "会员档案", action = "删除会员")
    public Result<Void> remove(@PathVariable Long id) {
        UserContext.requireRole("manager");
        memberService.remove(id);
        return Result.ok();
    }
}
