package vn.bluemoon.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.bluemoon.service.FeeFilter;
import vn.bluemoon.service.PageRequest;
import vn.bluemoon.service.PageResult;
import vn.bluemoon.exception.ResourceNotFoundException;
import java.time.LocalDate;
import java.util.*;

@Repository
public class FeeRepository {
    private final JdbcTemplate jdbc;
    public FeeRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    private static final String FEES = """
        SELECT fr.id, h.id AS householdId, h.household_code AS householdCode,
          h.owner_name AS ownerName, h.phone, a.apartment_code AS apartmentCode,
          fc.id AS campaignId, fc.campaign_name AS campaignName, ft.id AS feeTypeId,
          ft.fee_code AS feeCode, ft.fee_name AS feeName, ft.category,
          fc.billing_month AS billingMonth, fc.billing_year AS billingYear,
          fc.due_date AS dueDate, fc.status AS campaignStatus,
          fr.amount_due AS amountDue, fr.amount_paid AS amountPaid,
          GREATEST(fr.amount_due - fr.amount_paid, 0) AS amountRemaining, fr.status
        FROM fee_records fr
        JOIN households h ON h.id=fr.household_id
        JOIN apartments a ON a.id=h.apartment_id
        JOIN fee_campaigns fc ON fc.id=fr.campaign_id
        JOIN fee_types ft ON ft.id=fc.fee_type_id
        """;

    private static final String JOINS = FEES.substring(FEES.indexOf("FROM fee_records"));
    private record Query(String sql, List<Object> args) { }
    private Query filtered(FeeFilter f, LocalDate today) {
        StringBuilder sql = new StringBuilder(JOINS + " WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (f.month() != null) add(sql, args, "fc.billing_month = ?", f.month());
        if (f.year() != null) add(sql, args, "fc.billing_year = ?", f.year());
        // Fee date ranges refer to billing periods. History uses actual payment dates.
        if (f.fromDate() != null) {
            sql.append(" AND (fc.billing_year > ? OR (fc.billing_year = ? AND fc.billing_month >= ?))");
            args.add(f.fromDate().getYear()); args.add(f.fromDate().getYear()); args.add(f.fromDate().getMonthValue());
        }
        if (f.toDate() != null) {
            sql.append(" AND (fc.billing_year < ? OR (fc.billing_year = ? AND fc.billing_month <= ?))");
            args.add(f.toDate().getYear()); args.add(f.toDate().getYear()); args.add(f.toDate().getMonthValue());
        }
        if (!f.category().equals("ALL")) add(sql, args, "ft.category = ?", f.category());
        if (f.householdId() != null) add(sql, args, "h.id = ?", f.householdId());
        if (f.campaignId() != null) add(sql, args, "fc.id = ?", f.campaignId());
        if (f.feeTypeId() != null) add(sql, args, "ft.id = ?", f.feeTypeId());
        if (f.recordId() != null) add(sql, args, "fr.id = ?", f.recordId());
        if (f.status().equals("OVERDUE")) {
            sql.append(" AND ft.category='MANDATORY' AND fr.amount_paid < fr.amount_due");
            add(sql, args, "fc.due_date < ?", today);
        } else if (!f.status().equals("ALL")) add(sql, args, "fr.status = ?", f.status());
        if (!f.keyword().isBlank()) {
            sql.append(" AND (LOWER(a.apartment_code) LIKE ? ESCAPE '!' OR LOWER(h.household_code) LIKE ? ESCAPE '!'"
                    + " OR LOWER(h.owner_name) LIKE ? ESCAPE '!' OR LOWER(ft.fee_name) LIKE ? ESCAPE '!'"
                    + " OR LOWER(fc.campaign_name) LIKE ? ESCAPE '!')");
            for (int i=0; i<5; i++) args.add(pattern(f.keyword()));
        }
        return new Query(sql.toString(),args);
    }
    private static final String AGGREGATES = """
        COALESCE(SUM(CASE WHEN category='MANDATORY' THEN amount_due ELSE 0 END),0) AS totalDue,
        COALESCE(SUM(CASE WHEN category='MANDATORY' THEN amount_paid ELSE 0 END),0) AS totalPaid,
        COALESCE(SUM(CASE WHEN category='VOLUNTARY' THEN amount_paid ELSE 0 END),0) AS voluntaryPaid,
        COALESCE(SUM(CASE WHEN category='VOLUNTARY' THEN amount_due ELSE 0 END),0) AS voluntaryTarget,
        COALESCE(SUM(CASE WHEN category='MANDATORY' AND status='PAID' THEN 1 ELSE 0 END),0) AS paidCount,
        COALESCE(SUM(CASE WHEN category='MANDATORY' AND status='PARTIAL' THEN 1 ELSE 0 END),0) AS partialCount,
        COALESCE(SUM(CASE WHEN category='MANDATORY' AND status NOT IN ('PAID','PARTIAL') THEN 1 ELSE 0 END),0) AS unpaidCount,
        COALESCE(SUM(is_overdue),0) AS overdueCount, COUNT(*) AS recordCount
        """;
    private Query ledger(FeeFilter f, LocalDate today) {
        Query q=filtered(f,today);
        var args=new ArrayList<Object>(); args.add(today); args.addAll(q.args());
        return new Query("SELECT fr.id,fr.amount_due,fr.amount_paid,fr.status,ft.category,ft.id AS feeTypeId,"
            +"ft.fee_name AS feeName,fc.billing_year,fc.billing_month,"
            +"CASE WHEN ft.category='MANDATORY' AND fr.amount_paid<fr.amount_due AND fc.due_date<? THEN 1 ELSE 0 END AS is_overdue "
            +q.sql(),args);
    }
    private static String groupKey(String groupBy) {
        return switch(groupBy) {
            case "TIME" -> "CONCAT(billing_year,'-',LPAD(CONCAT('',billing_month),2,'0'))";
            case "STATUS" -> "CONCAT(category,' / ',CASE WHEN is_overdue=1 THEN 'OVERDUE' ELSE status END)";
            default -> "CONCAT('',feeTypeId)";
        };
    }
    public Map<String,Object> summary(FeeFilter f, LocalDate today) {
        Query q=ledger(f,today);
        return jdbc.queryForMap("SELECT "+AGGREGATES+" FROM ("+q.sql()+") ledger",q.args().toArray());
    }
    public List<Map<String,Object>> groups(FeeFilter f, LocalDate today) {
        Query q=ledger(f,today); String key=groupKey(f.groupBy());
        String label=f.groupBy().equals("FEE")?"feeName":key;
        return jdbc.queryForList("SELECT "+key+" AS `key`,"+label+" AS label,"+AGGREGATES
            +" FROM ("+q.sql()+") ledger GROUP BY "+key+","+label+" ORDER BY "+key,q.args().toArray());
    }
    public PageResult fees(FeeFilter f, LocalDate today, PageRequest page, String selectedGroup, long total) {
        if(selectedGroup==null || selectedGroup.isBlank()) {
            Query filtered=filtered(f,today); var values=new ArrayList<>(filtered.args());
            values.add(page.size()); values.add(page.offset());
            String select=FEES.substring(0,FEES.indexOf("FROM fee_records"));
            var rows=normalize(jdbc.queryForList(select+filtered.sql()
                +" ORDER BY fc.billing_year DESC,fc.billing_month DESC,fr.id LIMIT ? OFFSET ?",values.toArray()));
            return new PageResult(rows,page.metadata(total),Map.of());
        }
        Query q=ledger(f,today); var args=new ArrayList<>(q.args());
        String ids="SELECT id FROM ("+q.sql()+") ledger";
        if(selectedGroup!=null && !selectedGroup.isBlank()) {
            if(selectedGroup.length()>100) throw new vn.bluemoon.exception.BusinessException("Nhóm thống kê không hợp lệ.");
            ids+=" WHERE "+groupKey(f.groupBy())+"=?"; args.add(selectedGroup);
        }
        long count=jdbc.queryForObject("SELECT COUNT(*) FROM ("+ids+") matching",Long.class,args.toArray());
        // Join the filtered IDs before LIMIT; summaries deliberately use the entire filter above.
        String sql=FEES+" JOIN ("+ids+") matching ON matching.id=fr.id"
            +" ORDER BY fc.billing_year DESC,fc.billing_month DESC,fr.id LIMIT ? OFFSET ?";
        args.add(page.size()); args.add(page.offset());
        return new PageResult(normalize(jdbc.queryForList(sql,args.toArray())),page.metadata(count),Map.of());
    }
    public Map<String, Object> fee(long id) {
        return one(normalize(jdbc.queryForList(FEES + " WHERE fr.id=?", id)), "Khoản phải thu không tồn tại.");
    }
    public Map<String, Object> lockFee(long id) {
        return one(jdbc.queryForList("SELECT * FROM fee_records WHERE id=? FOR UPDATE", id), "Khoản phải thu không tồn tại.");
    }
    private static Map<String, Object> one(List<Map<String, Object>> rows, String message) {
        if (rows.isEmpty()) throw new ResourceNotFoundException(message);
        return rows.get(0);
    }
    private static void add(StringBuilder sql, List<Object> args, String condition, Object value) {
        sql.append(" AND ").append(condition); args.add(value);
    }
    private static String pattern(String keyword) {
        return "%" + keyword.trim().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
    public Map<String, Object> options() {
        return Map.of("households", jdbc.queryForList("SELECT id, household_code AS code, owner_name AS name FROM households ORDER BY household_code"),
                "campaigns", jdbc.queryForList("SELECT id, campaign_name AS name FROM fee_campaigns ORDER BY billing_year DESC, billing_month DESC, id"),
                "feeTypes", jdbc.queryForList("SELECT id, fee_name AS name, category FROM fee_types ORDER BY id"));
    }
    private static final String PAYMENTS = """
        SELECT p.id, p.fee_record_id AS feeRecordId, p.amount, p.payment_date AS paymentDate,
          p.payment_method AS paymentMethod, p.payer_name AS payerName, p.note,
          u.full_name AS collectorName, h.household_code AS householdCode,
          h.id AS householdId, h.owner_name AS ownerName, a.apartment_code AS apartmentCode,
          fc.id AS campaignId, fc.campaign_name AS campaignName, ft.fee_name AS feeName, ft.category
        FROM payments p
        JOIN fee_records fr ON fr.id=p.fee_record_id
        JOIN households h ON h.id=fr.household_id
        JOIN apartments a ON a.id=h.apartment_id
        JOIN fee_campaigns fc ON fc.id=fr.campaign_id
        JOIN fee_types ft ON ft.id=fc.fee_type_id
        LEFT JOIN users u ON u.id=p.created_by
        """;
    public PageResult payments(Long householdId, Long campaignId, Long recordId,
                              Long paymentId, LocalDate from, LocalDate to, String method,
                              Long feeTypeId, PageRequest page) {
        StringBuilder where=new StringBuilder(" WHERE 1=1");
        List<Object> args=new ArrayList<>();
        if(householdId!=null) add(where,args,"fr.household_id=?",householdId);
        if(campaignId!=null) add(where,args,"fr.campaign_id=?",campaignId);
        if(recordId!=null) add(where,args,"p.fee_record_id=?",recordId);
        if(feeTypeId!=null) add(where,args,"fc.fee_type_id=?",feeTypeId);
        if(paymentId!=null) add(where,args,"p.id=?",paymentId);
        if(from!=null) add(where,args,"p.payment_date>=?",from.atStartOfDay());
        if(to!=null) add(where,args,"p.payment_date<?",to.plusDays(1).atStartOfDay());
        if(!method.equals("ALL")) add(where,args,"p.payment_method=?",method);
        String joins=" FROM payments p";
        if(householdId!=null || campaignId!=null || feeTypeId!=null)
            joins+=" JOIN fee_records fr ON fr.id=p.fee_record_id";
        if(feeTypeId!=null) joins+=" JOIN fee_campaigns fc ON fc.id=fr.campaign_id";
        var totals=jdbc.queryForMap("SELECT COUNT(*) AS totalElements,COALESCE(SUM(p.amount),0) AS totalAmount "+joins+where,args.toArray());
        long count=((Number)totals.get("totalElements")).longValue();
        args.add(page.size()); args.add(page.offset());
        // Fetch only the page IDs before joining display fields; the date index serves the ordering.
        String ids="SELECT p.id"+joins+where+" ORDER BY p.payment_date DESC,p.id DESC LIMIT ? OFFSET ?";
        String dataSql=recordId!=null || paymentId!=null
            ? PAYMENTS+where+" ORDER BY p.payment_date DESC,p.id DESC LIMIT ? OFFSET ?"
            : PAYMENTS+" JOIN ("+ids+") page_ids ON page_ids.id=p.id ORDER BY p.payment_date DESC,p.id DESC";
        var rows=normalize(jdbc.queryForList(dataSql,args.toArray()));
        return new PageResult(rows,page.metadata(count),Map.of("totalAmount",totals.get("totalAmount")));
    }
    public Map<String,Object> payment(long id) {
        return one(normalize(jdbc.queryForList(PAYMENTS+" WHERE p.id=?",id)),"Giao dịch không tồn tại.");
    }
    public List<Map<String,Object>> recentCampaigns(int limit) {
        return normalize(jdbc.queryForList("""
            SELECT fc.id AS campaignId, fc.campaign_name AS campaignName,
              fc.billing_month AS billingMonth, fc.billing_year AS billingYear,
              fc.created_at AS createdAt
            FROM fee_campaigns fc ORDER BY fc.created_at DESC, fc.id DESC LIMIT ?
            """, limit));
    }
    public static List<Map<String,Object>> normalize(List<Map<String,Object>> rows) {
        for (Map<String,Object> row: rows) row.replaceAll((key,value) -> {
            if (value instanceof java.sql.Timestamp timestamp) return timestamp.toLocalDateTime();
            if (value instanceof java.sql.Date date) return date.toLocalDate();
            return value;
        });
        return rows;
    }
}
