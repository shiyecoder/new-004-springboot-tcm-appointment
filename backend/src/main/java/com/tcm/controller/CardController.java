package com.tcm.controller;

import com.tcm.common.LogOperation;
import com.tcm.common.PageResult;
import com.tcm.common.R;
import com.tcm.common.RequireRole;
import com.tcm.entity.CourseCard;
import com.tcm.service.CardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 疗程卡接口：售卡、我的卡、退卡审批、延期。
 */
@RestController
@RequestMapping("/api/card")
public class CardController {

    private final CardService cardService;

    public CardController(CardService cardService) {
        this.cardService = cardService;
    }

    @GetMapping("/page")
    @RequireRole({"manager", "reception"})
    public R<PageResult<CourseCard>> page(@RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "10") int size,
                                          @RequestParam(required = false) Integer status,
                                          @RequestParam(required = false) Long itemId,
                                          @RequestParam(required = false) String keyword) {
        return R.ok(cardService.page(page, size, status, itemId, keyword));
    }

    /** 顾客端：我的疗程卡 */
    @GetMapping("/my")
    public R<List<CourseCard>> my(@RequestParam(required = false) Integer status) {
        return R.ok(cardService.my(status));
    }

    @GetMapping("/{id}")
    public R<CourseCard> detail(@PathVariable Long id) {
        return R.ok(cardService.detail(id));
    }

    @GetMapping("/{id}/records")
    public R<List<Map<String, Object>>> records(@PathVariable Long id) {
        return R.ok(cardService.detailRecords(id));
    }

    /** 购卡：顾客自助或前台代售 */
    @PostMapping
    @RequireRole({"manager", "reception", "customer"})
    @LogOperation(module = "疗程卡", action = "售卡")
    public R<CourseCard> create(@RequestBody Map<String, Object> body) {
        return R.ok(cardService.create(body));
    }

    /** 申请退卡：进入审批中，不直接退款 */
    @PostMapping("/{id}/refund")
    @LogOperation(module = "疗程卡", action = "申请退卡")
    public R<Map<String, Object>> refund(@PathVariable Long id,
                                         @RequestBody(required = false) Map<String, Object> body) {
        String reason = body == null ? null : String.valueOf(body.getOrDefault("reason", ""));
        return R.ok(cardService.refund(id, reason));
    }

    /** 馆长审批退卡 */
    @PutMapping("/{id}/approve")
    @RequireRole({"manager"})
    @LogOperation(module = "疗程卡", action = "审批退卡")
    public R<Map<String, Object>> approve(@PathVariable Long id,
                                          @RequestParam(defaultValue = "true") boolean pass) {
        return R.ok(cardService.approveRefund(id, pass));
    }

    /** 延期一次（需馆长审批，本接口即审批动作） */
    @PutMapping("/{id}/extend")
    @RequireRole({"manager"})
    @LogOperation(module = "疗程卡", action = "卡延期")
    public R<Map<String, Object>> extend(@PathVariable Long id,
                                         @RequestParam(required = false) Integer days) {
        return R.ok(cardService.extend(id, days));
    }
}
