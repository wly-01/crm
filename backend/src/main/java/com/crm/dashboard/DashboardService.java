package com.crm.dashboard;

import com.crm.analytics.AnalyticsMapper;
import com.crm.auth.BusinessAccess;
import com.crm.auth.DataScope;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private final AnalyticsMapper db;
    private final BusinessAccess access;
    private final DataScope scope;

    private static Long id(Object value) { return value instanceof Number n ? n.longValue() : null; }
    private static BigDecimal money(Object value) { return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString()); }
    private static LocalDate date(Object value) { return value == null ? null : LocalDate.parse(value.toString().substring(0, 10)); }
    private static boolean yes(Object value) { return Boolean.TRUE.equals(value) || "1".equals(String.valueOf(value)); }
    private static boolean within(Object value, LocalDate start, LocalDate end) {
        LocalDate day = date(value);
        return day != null && !day.isBefore(start) && !day.isAfter(end);
    }
    private static boolean afterConversion(Object value, Object converted) {
        return value != null && converted != null && !LocalDateTime.parse(value.toString().replace(' ', 'T'))
                .isBefore(LocalDateTime.parse(converted.toString().replace(' ', 'T')));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> charts(String period) {
        if (!List.of("month", "quarter", "year").contains(period == null ? "" : period)) throw new BusinessException("统计周期不正确");
        if (!access.allowed("/api/dashboard/charts", "GET")) throw new BusinessException("没有工作台查看权限");
        LocalDate end = LocalDate.now();
        LocalDate start = switch (period) {
            case "year" -> end.withDayOfYear(1);
            case "quarter" -> end.withMonth((end.getMonthValue() - 1) / 3 * 3 + 1).withDayOfMonth(1);
            default -> end.withDayOfMonth(1);
        };
        boolean orderAccess = access.allowed("/api/sales-orders", "GET");
        List<Map<String, Object>> orders = orderAccess
                ? db.orders().stream().filter(o -> scope.readOrder(id(o.get("owner_id")))).toList() : List.of();
        return Map.of("period", period, "start", start, "end", end, "generatedAt", LocalDateTime.now(),
                "trend", trend(period, start, end, orders, orderAccess),
                "funnel", funnel(start, end, orders, orderAccess));
    }

    private Map<String, Object> trend(String period, LocalDate start, LocalDate end, List<Map<String, Object>> orders, boolean available) {
        String note = "销售按确认日期归期；净销售额扣除对应订单已验收退货，后续退货会更新原确认日期的净额。草稿、取消订单不计入。";
        if (!available) return Map.of("available", false, "reason", "当前账号没有订单查看权限", "rows", List.of(), "note", note);
        boolean monthly = period.equals("year");
        Map<String, Map<String, Object>> buckets = new LinkedHashMap<>();
        for (LocalDate day = start; !day.isAfter(end); day = monthly ? day.plusMonths(1) : day.plusDays(1)) {
            String key = monthly ? YearMonth.from(day).toString() : day.toString();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", key); row.put("gross", BigDecimal.ZERO); row.put("net", BigDecimal.ZERO); row.put("orders", 0);
            buckets.put(key, row);
        }
        BigDecimal gross = BigDecimal.ZERO, net = BigDecimal.ZERO;
        int count = 0;
        for (var order : orders) {
            if (!"已确认".equals(order.get("status")) || !within(order.get("confirmed_at"), start, end)) continue;
            LocalDate day = date(order.get("confirmed_at"));
            var row = buckets.get(monthly ? YearMonth.from(day).toString() : day.toString());
            BigDecimal value = money(order.get("payable_amount")), currentNet = money(order.get("net_amount"));
            row.put("gross", money(row.get("gross")).add(value)); row.put("net", money(row.get("net")).add(currentNet));
            row.put("orders", (Integer) row.get("orders") + 1);
            gross = gross.add(value); net = net.add(currentNet); count++;
        }
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        return Map.of("available", true, "rows", new ArrayList<>(buckets.values()), "gross", gross, "net", net,
                "orders", count, "dailyAverage", gross.divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP),
                "bucket", monthly ? "month" : "day", "note", note);
    }

    private Map<String, Object> funnel(LocalDate start, LocalDate end, List<Map<String, Object>> orders, boolean orderAccess) {
        String note = "仅统计已分配、未入池且当前可见的销售线索。以所选期间新建的同批线索展示截至目前的进展；缺少真实关联或转化时间不推测后续订单，不代表历史期末快照。";
        if (!orderAccess || !access.allowed("/api/leads", "GET") || !access.allowed("/api/customers", "GET"))
            return Map.of("available", false, "reason", "当前账号缺少线索、客户或订单查看权限，无法展示完整转化漏斗", "rows", List.of(), "note", note);
        Set<Long> customers = new HashSet<>();
        db.customers().stream().filter(c -> !yes(c.get("in_pool")) && scope.readCustomer(id(c.get("owner_id"))))
                .forEach(c -> customers.add(id(c.get("id"))));
        Map<Long, List<Map<String, Object>>> byCustomer = new HashMap<>();
        for (var order : orders) if (!"已取消".equals(order.get("status")))
            byCustomer.computeIfAbsent(id(order.get("customer_id")), unused -> new ArrayList<>()).add(order);
        long[] totals = new long[5];
        long unlinked = 0;
        for (var lead : db.leads()) {
            boolean visible = !yes(lead.get("in_pool")) && lead.get("owner_id") != null
                    && access.canReadLead(id(lead.get("owner_id")));
            if (!visible || !within(lead.get("created_at"), start, end)) continue;
            totals[0]++;
            boolean converted = "已转化".equals(lead.get("status"));
            if (converted || "已联系".equals(lead.get("status")) || lead.get("contacted_at") != null) totals[1]++;
            Long customer = id(lead.get("converted_customer_id"));
            boolean linked = converted && customers.contains(customer) && within(lead.get("converted_at"), start, end)
                    && afterConversion(lead.get("converted_at"), lead.get("created_at"));
            if (!linked) { if (converted) unlinked++; continue; }
            totals[2]++;
            var downstream = byCustomer.getOrDefault(customer, List.of()).stream()
                    .filter(o -> within(o.get("created_at"), start, end) && afterConversion(o.get("created_at"), lead.get("converted_at"))).toList();
            // 每条线索每阶段至多计一次，不把关联客户的多张订单重复累计成多条线索。
            if (!downstream.isEmpty()) totals[3]++;
            if (downstream.stream().anyMatch(o -> "已确认".equals(o.get("status")) && within(o.get("confirmed_at"), start, end)
                    && afterConversion(o.get("confirmed_at"), lead.get("converted_at")))) totals[4]++;
        }
        var rows = new ArrayList<Map<String, Object>>();
        String[] names = {"新增线索", "已联系或转化", "可追溯转客户", "产生有效订单", "订单已确认"};
        for (int i = 0; i < names.length; i++) rows.add(Map.of("name", names[i], "value", totals[i]));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("available", true); result.put("rows", rows); result.put("leads", totals[0]); result.put("confirmed", totals[4]);
        result.put("unlinked", unlinked); result.put("conversionRate", totals[0] == 0 ? null : BigDecimal.valueOf(100 * totals[4]).divide(BigDecimal.valueOf(totals[0]), 1, RoundingMode.HALF_UP));
        result.put("note", note);
        return result;
    }
}
