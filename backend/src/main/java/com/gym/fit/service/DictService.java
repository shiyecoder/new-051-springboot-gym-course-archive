package com.gym.fit.service;

import org.springframework.stereotype.Service;

import java.util.*;

/** 字典：状态文案与下拉项统一由后端下发，前端不写死中文（需求文档 5.2 /api/dict/{type}） */
@Service
public class DictService {

    public Map<String, Object> all() {
        Map<String, Object> m = new LinkedHashMap<>();
        for (String t : Arrays.asList("goal", "memberStatus", "packageStatus", "bookingStatus",
                "planStatus", "scheduleStatus", "gender", "scoreLevel", "noticeTarget", "publishStatus")) {
            m.put(t, one(t));
        }
        return m;
    }

    public List<Map<String, Object>> one(String type) {
        List<Map<String, Object>> list = new ArrayList<>();
        switch (type) {
            case "goal":
                list.add(item("减脂", "减脂"));
                list.add(item("增肌", "增肌"));
                list.add(item("塑形", "塑形"));
                list.add(item("体态矫正", "体态矫正"));
                list.add(item("产后修复", "产后修复"));
                break;
            case "memberStatus":
                list.add(item(1, "在练"));
                list.add(item(2, "暂停"));
                list.add(item(3, "流失"));
                break;
            case "packageStatus":
                list.add(item(1, "有效"));
                list.add(item(2, "用完"));
                list.add(item(3, "过期"));
                break;
            case "bookingStatus":
                list.add(item(0, "待上"));
                list.add(item(1, "已完成"));
                list.add(item(2, "已取消"));
                list.add(item(3, "爽约"));
                break;
            case "planStatus":
                list.add(item(1, "进行中"));
                list.add(item(2, "已完成"));
                break;
            case "scheduleStatus":
                list.add(item(1, "可约"));
                list.add(item(2, "已满"));
                list.add(item(3, "停课"));
                break;
            case "gender":
                list.add(item(1, "男"));
                list.add(item(2, "女"));
                break;
            case "scoreLevel":
                list.add(item(5, "5 分 非常满意"));
                list.add(item(4, "4 分 满意"));
                list.add(item(3, "3 分 一般"));
                list.add(item(2, "2 分 不满意"));
                list.add(item(1, "1 分 很差"));
                break;
            case "noticeTarget":
                list.add(item("all", "全体"));
                list.add(item("member", "仅会员"));
                list.add(item("coach", "仅教练"));
                break;
            case "publishStatus":
                list.add(item(0, "草稿"));
                list.add(item(1, "已发布"));
                list.add(item(2, "已下线"));
                break;
            default:
                break;
        }
        return list;
    }

    private Map<String, Object> item(Object value, String label) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("value", value);
        m.put("label", label);
        return m;
    }
}
