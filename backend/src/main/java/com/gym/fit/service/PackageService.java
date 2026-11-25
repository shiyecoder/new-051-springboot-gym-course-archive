package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gym.fit.common.BizException;
import com.gym.fit.common.PageResult;
import com.gym.fit.entity.*;
import com.gym.fit.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 课包：定价（店长）、购买与续费、课时账户。
 * 关键规则（需求文档 3.4）：课包过期不可约课，续费可激活。
 */
@Service
public class PackageService {

    @Autowired private PackageProductMapper productMapper;
    @Autowired private CoursePackageMapper packageMapper;
    @Autowired private MemberMapper memberMapper;
    @Autowired private BookingMapper bookingMapper;
    @Autowired private MemberService memberService;

    @Value("${app.renew-remind-days:15}")
    private int remindDays;

    // ---------------- 课包产品（定价） ----------------

    public PageResult<Map<String, Object>> productPage(long page, long size, Integer status) {
        LambdaQueryWrapper<PackageProduct> q = new LambdaQueryWrapper<>();
        if (status != null) q.eq(PackageProduct::getStatus, status);
        q.orderByAsc(PackageProduct::getSort).orderByAsc(PackageProduct::getId);
        Page<PackageProduct> p = productMapper.selectPage(new Page<>(page, size), q);
        List<Map<String, Object>> records = new ArrayList<>();
        for (PackageProduct pr : p.getRecords()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", pr.getId());
            r.put("code", pr.getCode());
            r.put("name", pr.getName());
            r.put("totalSessions", pr.getTotalSessions());
            r.put("price", pr.getPrice());
            r.put("validDays", pr.getValidDays());
            r.put("cover", pr.getCover());
            r.put("tags", pr.getTags());
            r.put("description", pr.getDescription());
            r.put("sort", pr.getSort());
            r.put("status", pr.getStatus());
            // 单品课单价，定价页用来对比
            if (pr.getPrice() != null && pr.getTotalSessions() != null && pr.getTotalSessions() > 0) {
                r.put("unitPrice", pr.getPrice().divide(new BigDecimal(pr.getTotalSessions()), 2, BigDecimal.ROUND_HALF_UP));
            }
            Long sold = packageMapper.selectCount(new LambdaQueryWrapper<CoursePackage>()
                    .eq(CoursePackage::getProductId, pr.getId()));
            r.put("soldCount", sold == null ? 0 : sold);
            records.add(r);
        }
        return PageResult.of(records, p.getTotal(), page, size);
    }

    public List<PackageProduct> products(boolean onlyOnSale) {
        LambdaQueryWrapper<PackageProduct> q = new LambdaQueryWrapper<>();
        if (onlyOnSale) q.eq(PackageProduct::getStatus, 1);
        q.orderByAsc(PackageProduct::getSort);
        return productMapper.selectList(q);
    }

    public PackageProduct saveProduct(PackageProduct p) {
        if (p.getName() == null || p.getName().trim().isEmpty()) throw new BizException(400, "请填写产品名称");
        if (p.getTotalSessions() == null || p.getTotalSessions() <= 0) throw new BizException(400, "总节数必须大于 0");
        if (p.getPrice() == null || p.getPrice().compareTo(BigDecimal.ZERO) <= 0) throw new BizException(400, "售价必须大于 0");
        if (p.getId() == null) {
            if (p.getCode() == null || p.getCode().isEmpty()) p.setCode("PK" + System.currentTimeMillis() % 100000);
            if (p.getValidDays() == null) p.setValidDays(90);
            if (p.getSort() == null) p.setSort(99);
            if (p.getStatus() == null) p.setStatus(1);
            p.setCreateTime(LocalDateTime.now());
            p.setUpdateTime(LocalDateTime.now());
            productMapper.insert(p);
        } else {
            p.setUpdateTime(LocalDateTime.now());
            productMapper.updateById(p);
        }
        return p;
    }

    public void removeProduct(Long id) {
        Long sold = packageMapper.selectCount(new LambdaQueryWrapper<CoursePackage>().eq(CoursePackage::getProductId, id));
        if (sold != null && sold > 0) throw new BizException(400, "该产品已产生订单，只能下架不能删除");
        productMapper.deleteById(id);
    }

    // ---------------- 课时账户 ----------------

    public PageResult<Map<String, Object>> page(long page, long size, String keyword, Integer status,
                                                Long coachId, Long memberId) {
        LambdaQueryWrapper<CoursePackage> q = new LambdaQueryWrapper<>();
        if (status != null) q.eq(CoursePackage::getStatus, status);
        if (coachId != null) q.eq(CoursePackage::getCoachId, coachId);
        if (memberId != null) q.eq(CoursePackage::getMemberId, memberId);
        if (keyword != null && !keyword.trim().isEmpty()) {
            q.and(w -> w.like(CoursePackage::getPackageNo, keyword.trim()));
        }
        q.orderByDesc(CoursePackage::getCreateTime).orderByDesc(CoursePackage::getId);

        Page<CoursePackage> p = packageMapper.selectPage(new Page<>(page, size), q);
        Map<Long, String> coachNames = memberService.coachNameMap();
        Map<Long, Member> members = new HashMap<>();
        Map<Long, PackageProduct> products = new HashMap<>();
        List<Map<String, Object>> records = new ArrayList<>();
        for (CoursePackage cp : p.getRecords()) {
            Member m = members.computeIfAbsent(cp.getMemberId(), id -> memberMapper.selectById(id));
            PackageProduct pr = cp.getProductId() == null ? null
                    : products.computeIfAbsent(cp.getProductId(), id -> productMapper.selectById(id));
            records.add(packageMap(cp, m, pr, coachNames));
        }
        return PageResult.of(records, p.getTotal(), page, size);
    }

    /** 购买课包：按产品的节数与有效天数生成课时账户 */
    @Transactional
    public CoursePackage buy(Long memberId, Long productId, Long coachId, Long buyerUserId) {
        Member m;
        if (memberId == null) {
            m = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                    .eq(Member::getUserId, buyerUserId).last("limit 1"));
            if (m == null) throw new BizException(400, "请先完善会员档案");
        } else {
            m = memberMapper.selectById(memberId);
        }
        if (m == null) throw new BizException(404, "会员不存在");
        PackageProduct pr = productMapper.selectById(productId);
        if (pr == null || pr.getStatus() == null || pr.getStatus() == 0) throw new BizException(400, "该课包已下架");
        Long finalCoach = coachId != null ? coachId : m.getCoachId();
        if (finalCoach == null) throw new BizException(400, "请选择教练");

        CoursePackage cp = new CoursePackage();
        long count = packageMapper.selectCount(null);
        cp.setPackageNo("PKG" + LocalDate.now().getYear() + String.format("%04d", (int) count + 1));
        cp.setProductId(productId);
        cp.setMemberId(m.getId());
        cp.setCoachId(finalCoach);
        cp.setTotalSessions(pr.getTotalSessions());
        cp.setUsedSessions(0);
        cp.setAmount(pr.getPrice());
        cp.setExpireDate(LocalDate.now().plusDays(pr.getValidDays()));
        cp.setStatus(1);
        cp.setCreateTime(LocalDateTime.now());
        cp.setUpdateTime(LocalDateTime.now());
        packageMapper.insert(cp);
        return cp;
    }

    /** 续费激活：过期或快用完的课包追加节数并顺延有效期（需求文档 3.4 第 1 条） */
    @Transactional
    public CoursePackage renew(Long packageId, Long productId) {
        CoursePackage cp = packageMapper.selectById(packageId);
        if (cp == null) throw new BizException(404, "课包不存在");
        PackageProduct pr = productMapper.selectById(productId == null ? cp.getProductId() : productId);
        if (pr == null) throw new BizException(400, "产品不存在");
        cp.setTotalSessions(cp.getTotalSessions() + pr.getTotalSessions());
        cp.setAmount(cp.getAmount().add(pr.getPrice()));
        LocalDate base = cp.getExpireDate() == null || cp.getExpireDate().isBefore(LocalDate.now())
                ? LocalDate.now() : cp.getExpireDate();
        cp.setExpireDate(base.plusDays(pr.getValidDays()));
        cp.setStatus(cp.getUsedSessions() >= cp.getTotalSessions() ? 2 : 1);
        cp.setUpdateTime(LocalDateTime.now());
        packageMapper.updateById(cp);
        return cp;
    }

    public void remove(Long id) {
        Long used = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>().eq(Booking::getPackageId, id));
        if (used != null && used > 0) throw new BizException(400, "该课包已有约课记录，不能删除");
        packageMapper.deleteById(id);
    }

    /** 会员本人课包（门户端） */
    public List<Map<String, Object>> mine(Long userId) {
        Member m = memberMapper.selectOne(new LambdaQueryWrapper<Member>().eq(Member::getUserId, userId).last("limit 1"));
        if (m == null) return Collections.emptyList();
        Map<Long, String> coachNames = memberService.coachNameMap();
        List<Map<String, Object>> list = new ArrayList<>();
        for (CoursePackage cp : packageMapper.selectList(new LambdaQueryWrapper<CoursePackage>()
                .eq(CoursePackage::getMemberId, m.getId()).orderByDesc(CoursePackage::getCreateTime))) {
            PackageProduct pr = cp.getProductId() == null ? null : productMapper.selectById(cp.getProductId());
            list.add(packageMap(cp, m, pr, coachNames));
        }
        return list;
    }

    /** 续课提醒：剩余节数 <= 3 或 15 天内到期 */
    public List<Map<String, Object>> reminders(Long memberId) {
        LambdaQueryWrapper<CoursePackage> q = new LambdaQueryWrapper<>();
        q.eq(CoursePackage::getStatus, 1);
        if (memberId != null) q.eq(CoursePackage::getMemberId, memberId);
        Map<Long, String> coachNames = memberService.coachNameMap();
        List<Map<String, Object>> list = new ArrayList<>();
        for (CoursePackage cp : packageMapper.selectList(q)) {
            int remain = cp.getTotalSessions() - cp.getUsedSessions();
            long days = LocalDate.now().until(cp.getExpireDate()).getDays();
            if (remain <= 3 || days <= remindDays) {
                Member m = memberMapper.selectById(cp.getMemberId());
                Map<String, Object> r = packageMap(cp, m, null, coachNames);
                r.put("reason", remain <= 3 ? "剩余 " + remain + " 节" : days + " 天后到期");
                list.add(r);
            }
        }
        return list;
    }

    private Map<String, Object> packageMap(CoursePackage cp, Member m, PackageProduct pr, Map<Long, String> coachNames) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", cp.getId());
        r.put("packageNo", cp.getPackageNo());
        r.put("productId", cp.getProductId());
        r.put("productName", pr == null ? "私教课包" : pr.getName());
        r.put("cover", pr == null ? null : pr.getCover());
        r.put("memberId", cp.getMemberId());
        r.put("memberName", m == null ? "-" : m.getName());
        r.put("avatar", m == null ? null : m.getAvatar());
        r.put("memberNo", m == null ? null : m.getMemberNo());
        r.put("coachId", cp.getCoachId());
        r.put("coachName", coachNames.getOrDefault(cp.getCoachId(), "-"));
        r.put("totalSessions", cp.getTotalSessions());
        r.put("usedSessions", cp.getUsedSessions());
        r.put("remainSessions", cp.getTotalSessions() - cp.getUsedSessions());
        r.put("amount", cp.getAmount());
        r.put("expireDate", cp.getExpireDate());
        r.put("status", cp.getStatus());
        r.put("createTime", cp.getCreateTime());
        long days = LocalDate.now().until(cp.getExpireDate()).getDays();
        r.put("daysLeft", days);
        r.put("expiring", cp.getStatus() == 1 && days >= 0 && days <= remindDays);
        return r;
    }
}
