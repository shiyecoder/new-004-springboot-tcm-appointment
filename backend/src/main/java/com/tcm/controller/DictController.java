package com.tcm.controller;

import com.tcm.common.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 字典接口：前端下拉框直接取，避免每个页面硬编码。
 */
@RestController
@RequestMapping("/api/dict")
public class DictController {

    private static final Map<String, List<Map<String, Object>>> DICT = new LinkedHashMap<>();

    static {
        DICT.put("category", List.of(
                item("推拿", "推拿"), item("针灸", "针灸"), item("艾灸", "艾灸"),
                item("拔罐", "拔罐"), item("外治", "外治")));
        DICT.put("appointStatus", List.of(
                item("0", "待服务"), item("1", "已完成"), item("2", "已取消"), item("3", "已爽约")));
        DICT.put("cardStatus", List.of(
                item("1", "有效"), item("2", "已用完"), item("3", "已过期"),
                item("4", "已退卡"), item("5", "退卡审批中")));
        DICT.put("role", List.of(
                item("manager", "馆长"), item("reception", "前台"),
                item("therapist", "技师"), item("customer", "顾客")));
        DICT.put("slot", List.of(
                item("09:00-10:00", "09:00-10:00"), item("10:00-11:00", "10:00-11:00"),
                item("11:00-12:00", "11:00-12:00"), item("13:30-14:30", "13:30-14:30"),
                item("14:30-15:30", "14:30-15:30"), item("15:30-16:30", "15:30-16:30"),
                item("16:30-17:30", "16:30-17:30")));
        DICT.put("scheduleStatus", List.of(
                item("0", "可约"), item("1", "已约"), item("2", "已锁"), item("3", "停用")));
    }

    @GetMapping("/{type}")
    public R<List<Map<String, Object>>> get(@PathVariable String type) {
        return R.ok(DICT.getOrDefault(type, List.of()));
    }

    @GetMapping("/all")
    public R<Map<String, List<Map<String, Object>>>> all() {
        return R.ok(DICT);
    }

    private static Map<String, Object> item(String value, String label) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("value", value);
        m.put("label", label);
        return m;
    }
}
