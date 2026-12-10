package vn.bluemoon.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.bluemoon.service.FeeFilter;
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

    public List<Map<String, Object>> fees(FeeFilter f, LocalDate today) {
        StringBuilder sql = new StringBuilder(FEES + " WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (f.month() != null) add(sql, args, "fc.billing_month = ?", f.month());
        if (f.year() != null) add(sql, args, "fc.billing_year = ?", f.year());
        // Fee date ranges refer to billing periods. History uses actual payment dates.
        if (f.fromDate() != null) add(sql, args, "(fc.billing_year * 100 + fc.billing_month) >= ?",
                f.fromDate().getYear() * 100 + f.fromDate().getMonthValue());
        if (f.toDate() != null) add(sql, args, "(fc.billing_year * 100 + fc.billing_month) <= ?",
                f.toDate().getYear() * 100 + f.toDate().getMonthValue());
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
        sql.append(" ORDER BY fc.billing_year DESC, fc.billing_month DESC, fr.id");
        return normalize(jdbc.queryForList(sql.toString(), args.toArray()));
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
    public List<Map<String, Object>> payments(Long householdId, Long campaignId, Long recordId,
                                            Long paymentId, LocalDate from, LocalDate to, String method) {
        return payments(householdId, campaignId, recordId, paymentId, from, to, method, null);
    }
    public List<Map<String, Object>> payments(Long householdId, Long campaignId, Long recordId,
                                            Long paymentId, LocalDate from, LocalDate to, String method, Long feeTypeId) {
        StringBuilder sql=new StringBuilder(PAYMENTS+" WHERE 1=1");
        List<Object> args=new ArrayList<>();
        if(householdId!=null) add(sql,args,"h.id=?",householdId);
        if(campaignId!=null) add(sql,args,"fc.id=?",campaignId);
        if(recordId!=null) add(sql,args,"fr.id=?",recordId);
        if(feeTypeId!=null) add(sql,args,"ft.id=?",feeTypeId);
        if(paymentId!=null) add(sql,args,"p.id=?",paymentId);
        if(from!=null) add(sql,args,"p.payment_date>=?",from.atStartOfDay());
        if(to!=null) add(sql,args,"p.payment_date<?",to.plusDays(1).atStartOfDay());
        if(!method.equals("ALL")) add(sql,args,"p.payment_method=?",method);
        sql.append(" ORDER BY p.payment_date DESC, p.id DESC");
        return normalize(jdbc.queryForList(sql.toString(),args.toArray()));
    }
    public Map<String,Object> payment(long id) {
        return one(payments(null,null,null,id,null,null,"ALL"),"Giao dịch không tồn tại.");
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
