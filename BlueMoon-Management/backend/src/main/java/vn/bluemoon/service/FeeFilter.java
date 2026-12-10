package vn.bluemoon.service;

import vn.bluemoon.exception.BusinessException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public record FeeFilter(Integer month, Integer year, String category, String status,
                        LocalDate fromDate, LocalDate toDate, Long householdId,
                        Long campaignId, Long feeTypeId, Long recordId, String groupBy, String keyword) {
    public static FeeFilter from(Map<String, String> p) {
        Integer month = integer(p.get("month"), 1, 12, "Tháng");
        Integer year = integer(p.get("year"), 1900, 9999, "Năm");
        LocalDate from = date(p.get("fromDate")), to = date(p.get("toDate"));
        checkRange(from, to);
        String keyword = p.getOrDefault("keyword", "").trim();
        if (keyword.length() > 100) throw new BusinessException("Từ khóa tối đa 100 ký tự.");
        return new FeeFilter(month, year,
                option(p.get("category"), "ALL", Set.of("ALL", "MANDATORY", "VOLUNTARY")),
                option(p.get("status"), "ALL", Set.of("ALL", "UNPAID", "PARTIAL", "PAID", "OVERDUE")),
                from, to, id(p.get("householdId")), id(p.get("campaignId")), id(p.get("feeTypeId")), id(p.get("recordId")),
                option(p.get("groupBy"), "FEE", Set.of("FEE", "TIME", "STATUS")), keyword);
    }
    public static String option(String value, String fallback, Set<String> allowed) {
        String result = value == null || value.isBlank() ? fallback : value.trim().toUpperCase(Locale.ROOT);
        if (!allowed.contains(result)) throw new BusinessException("Giá trị bộ lọc không hợp lệ: " + result);
        return result;
    }
    public static Integer integer(String v, int min, int max, String label) {
        if (v == null || v.isBlank()) return null;
        try { int n = Integer.parseInt(v); if (n >= min && n <= max) return n; }
        catch (NumberFormatException ignored) { }
        throw new BusinessException(label + " không hợp lệ.");
    }
    public static Long id(String v) {
        if (v == null || v.isBlank()) return null;
        try { long id = Long.parseLong(v); if (id > 0) return id; }
        catch (NumberFormatException ignored) { }
        throw new BusinessException("Mã định danh phải là số nguyên dương.");
    }
    public static LocalDate date(String v) {
        if (v == null || v.isBlank()) return null;
        try { return LocalDate.parse(v); }
        catch (RuntimeException e) { throw new BusinessException("Ngày phải có định dạng yyyy-MM-dd và tồn tại."); }
    }
    public static void checkRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to))
            throw new BusinessException("Ngày kết thúc không được trước ngày bắt đầu.");
    }
}
