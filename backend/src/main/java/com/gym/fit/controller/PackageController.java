package com.gym.fit.controller;

import com.gym.fit.common.PageResult;
import com.gym.fit.common.Result;
import com.gym.fit.common.UserContext;
import com.gym.fit.config.OpLog;
import com.gym.fit.entity.CoursePackage;
import com.gym.fit.entity.PackageProduct;
import com.gym.fit.service.PackageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 课包定价与课时账户（需求文档 3.2 / 5.3 POST /api/package） */
@RestController
@RequestMapping("/api")
public class PackageController {

    @Autowired private PackageService packageService;

    // ---------- 课包产品 ----------

    @GetMapping("/package-product/page")
    public Result<PageResult<Map<String, Object>>> productPage(@RequestParam(defaultValue = "1") long page,
                                                               @RequestParam(defaultValue = "10") long size,
                                                               @RequestParam(required = false) Integer status) {
        return Result.ok(packageService.productPage(page, size, status));
    }

    @GetMapping("/package-product/list")
    public Result<List<PackageProduct>> productList(@RequestParam(defaultValue = "false") boolean onlyOnSale) {
        return Result.ok(packageService.products(onlyOnSale));
    }

    @PostMapping("/package-product")
    @OpLog(module = "课包定价", action = "新增课包产品")
    public Result<PackageProduct> addProduct(@RequestBody PackageProduct p) {
        UserContext.requireRole("manager");
        return Result.ok(packageService.saveProduct(p));
    }

    @PutMapping("/package-product/{id}")
    @OpLog(module = "课包定价", action = "修改课包产品")
    public Result<PackageProduct> updateProduct(@PathVariable Long id, @RequestBody PackageProduct p) {
        UserContext.requireRole("manager");
        p.setId(id);
        return Result.ok(packageService.saveProduct(p));
    }

    @DeleteMapping("/package-product/{id}")
    @OpLog(module = "课包定价", action = "删除课包产品")
    public Result<Void> removeProduct(@PathVariable Long id) {
        UserContext.requireRole("manager");
        packageService.removeProduct(id);
        return Result.ok();
    }

    // ---------- 课时账户 ----------

    @GetMapping("/package/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) Long coachId,
                                                        @RequestParam(required = false) Long memberId) {
        return Result.ok(packageService.page(page, size, keyword, status, coachId, memberId));
    }

    @GetMapping("/package/mine")
    public Result<List<Map<String, Object>>> mine() {
        return Result.ok(packageService.mine(UserContext.id()));
    }

    @PostMapping("/package")
    @OpLog(module = "课包订单", action = "售出课包")
    public Result<CoursePackage> buy(@RequestBody Map<String, Object> body) {
        Long memberId = body.get("memberId") == null ? null : Long.valueOf(body.get("memberId").toString());
        Long productId = body.get("productId") == null ? null : Long.valueOf(body.get("productId").toString());
        Long coachId = body.get("coachId") == null ? null : Long.valueOf(body.get("coachId").toString());
        return Result.ok(packageService.buy(memberId, productId, coachId, UserContext.id()));
    }

    @PutMapping("/package/{id}/renew")
    @OpLog(module = "课包订单", action = "续费续课")
    public Result<CoursePackage> renew(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        Long productId = body == null || body.get("productId") == null ? null : Long.valueOf(body.get("productId").toString());
        return Result.ok(packageService.renew(id, productId));
    }

    @GetMapping("/package/reminders")
    public Result<List<Map<String, Object>>> reminders(@RequestParam(required = false) Long memberId) {
        return Result.ok(packageService.reminders(memberId));
    }

    @DeleteMapping("/package/{id}")
    @OpLog(module = "课包订单", action = "删除课包")
    public Result<Void> remove(@PathVariable Long id) {
        UserContext.requireRole("manager");
        packageService.remove(id);
        return Result.ok();
    }
}
