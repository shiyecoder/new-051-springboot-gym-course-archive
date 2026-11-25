package com.gym.fit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gym.fit.common.BizException;
import com.gym.fit.common.PageResult;
import com.gym.fit.entity.SysNotice;
import com.gym.fit.mapper.SysNoticeMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/** 公告：按角色定向推送（需求文档 4.3 公告表） */
@Service
public class NoticeService {

    private final SysNoticeMapper noticeMapper;

    public NoticeService(SysNoticeMapper noticeMapper) {
        this.noticeMapper = noticeMapper;
    }

    public PageResult<SysNotice> page(long page, long size, Integer status, String keyword) {
        LambdaQueryWrapper<SysNotice> q = new LambdaQueryWrapper<>();
        if (status != null) q.eq(SysNotice::getPublishStatus, status);
        if (keyword != null && !keyword.trim().isEmpty()) q.like(SysNotice::getTitle, keyword.trim());
        q.orderByDesc(SysNotice::getCreateTime);
        Page<SysNotice> p = noticeMapper.selectPage(new Page<>(page, size), q);
        return PageResult.of(p);
    }

    public List<SysNotice> latest(String role, int limit) {
        LambdaQueryWrapper<SysNotice> q = new LambdaQueryWrapper<SysNotice>()
                .eq(SysNotice::getPublishStatus, 1)
                .and(w -> w.eq(SysNotice::getTargetRole, "all").or().isNull(SysNotice::getTargetRole));
        if (role != null && !role.isEmpty() && !"all".equals(role)) {
            q.or(w -> w.eq(SysNotice::getPublishStatus, 1).eq(SysNotice::getTargetRole, role));
        }
        q.orderByDesc(SysNotice::getPublishAt).last("limit " + Math.max(1, limit));
        return noticeMapper.selectList(q);
    }

    public SysNotice detail(Long id) {
        SysNotice n = noticeMapper.selectById(id);
        if (n == null) throw new BizException(404, "公告不存在");
        return n;
    }

    public SysNotice save(SysNotice n) {
        if (n.getTitle() == null || n.getTitle().trim().isEmpty()) throw new BizException(400, "请填写公告标题");
        if (n.getContent() == null || n.getContent().trim().isEmpty()) throw new BizException(400, "请填写公告正文");
        if (n.getPublishStatus() == null) n.setPublishStatus(0);
        if (n.getTargetRole() == null || n.getTargetRole().isEmpty()) n.setTargetRole("all");
        if (n.getPublishStatus() == 1 && n.getPublishAt() == null) n.setPublishAt(LocalDateTime.now());
        if (n.getId() == null) {
            n.setCreateTime(LocalDateTime.now());
            noticeMapper.insert(n);
        } else {
            noticeMapper.updateById(n);
        }
        return n;
    }

    public void remove(Long id) {
        noticeMapper.deleteById(id);
    }
}
