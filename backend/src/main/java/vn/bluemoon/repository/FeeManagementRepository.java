package vn.bluemoon.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class FeeManagementRepository {
    private final JdbcTemplate jdbc;

    public FeeManagementRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public void lockType(long id) { jdbc.queryForMap("SELECT id FROM fee_types WHERE id=? FOR UPDATE",id); }
    public void lockCampaign(long id) { jdbc.queryForMap("SELECT id FROM fee_campaigns WHERE id=? FOR UPDATE",id); }
    public int recordCount(long id) { return jdbc.queryForObject("SELECT COUNT(*) FROM fee_records WHERE campaign_id=?",Integer.class,id); }
    public long actor(String username) { return jdbc.queryForObject("SELECT id FROM users WHERE username=? AND is_active=TRUE",Long.class,username); }

    public List<Map<String, Object>> feeTypes() { return jdbc.queryForList("SELECT * FROM fee_types ORDER BY id DESC"); }
    public Map<String, Object> feeType(long id) { return jdbc.queryForMap("SELECT * FROM fee_types WHERE id = ?", id); }
    public int feeCodeCount(String code, Long exceptId) {
        return exceptId == null ? jdbc.queryForObject("SELECT COUNT(*) FROM fee_types WHERE fee_code = ?", Integer.class, code)
                : jdbc.queryForObject("SELECT COUNT(*) FROM fee_types WHERE fee_code = ? AND id <> ?", Integer.class, code, exceptId);
    }
    public long insertFeeType(String code, String name, String category, BigDecimal price, String unit, String period, String description) {
        jdbc.update("INSERT INTO fee_types(fee_code,fee_name,category,unit_price,unit,billing_period,description) VALUES(?,?,?,?,?,?,?)", code,name,category,price,unit,period,description);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }
    public void updateFeeType(long id, String code, String name, String category, BigDecimal price, String unit, String period, String description) {
        jdbc.update("UPDATE fee_types SET fee_code=?,fee_name=?,category=?,unit_price=?,unit=?,billing_period=?,description=? WHERE id=?", code,name,category,price,unit,period,description,id);
    }
    public int feeTypeUsage(long id) { return jdbc.queryForObject("SELECT COUNT(*) FROM fee_campaigns WHERE fee_type_id=?", Integer.class, id); }
    public void deleteFeeType(long id) { jdbc.update("DELETE FROM fee_types WHERE id=?", id); }

    public List<Map<String, Object>> campaigns() { return jdbc.queryForList("SELECT fc.*, ft.fee_code AS feeCode, ft.fee_name AS feeName, ft.category, ft.unit_price AS unitPrice, ft.unit FROM fee_campaigns fc JOIN fee_types ft ON ft.id=fc.fee_type_id ORDER BY billing_year DESC,billing_month DESC,id DESC"); }
    public Map<String, Object> campaign(long id) { return jdbc.queryForMap("SELECT fc.*, ft.fee_code AS feeCode, ft.fee_name AS feeName, ft.category, ft.unit_price AS unitPrice, ft.unit FROM fee_campaigns fc JOIN fee_types ft ON ft.id=fc.fee_type_id WHERE fc.id=?", id); }
    public int campaignPeriodCount(long feeTypeId, int month, int year, Long exceptId) {
        return exceptId == null ? jdbc.queryForObject("SELECT COUNT(*) FROM fee_campaigns WHERE fee_type_id=? AND billing_month=? AND billing_year=?", Integer.class, feeTypeId,month,year)
                : jdbc.queryForObject("SELECT COUNT(*) FROM fee_campaigns WHERE fee_type_id=? AND billing_month=? AND billing_year=? AND id<>?", Integer.class, feeTypeId,month,year,exceptId);
    }
    public long insertCampaign(String name,long type,int month,int year,Date due) { jdbc.update("INSERT INTO fee_campaigns(campaign_name,fee_type_id,billing_month,billing_year,due_date,status) VALUES(?,?,?,?,?,'OPEN')",name,type,month,year,due); return jdbc.queryForObject("SELECT LAST_INSERT_ID()",Long.class); }
    public void updateCampaign(long id,String name,long type,int month,int year,Date due) { jdbc.update("UPDATE fee_campaigns SET campaign_name=?,fee_type_id=?,billing_month=?,billing_year=?,due_date=? WHERE id=? AND status='OPEN'",name,type,month,year,due,id); }
    public void closeCampaign(long id) { jdbc.update("UPDATE fee_campaigns SET status='CLOSED' WHERE id=? AND status='OPEN'",id); }
    public List<Map<String,Object>> activeHouseholds() { return jdbc.queryForList("SELECT h.id, a.area, (SELECT COUNT(*) FROM vehicles v WHERE v.household_id=h.id AND v.status='ACTIVE') AS vehicleCount FROM households h JOIN apartments a ON a.id=h.apartment_id WHERE h.status='ACTIVE'"); }
    public void insertRecords(long campaignId, long householdId, BigDecimal due) { jdbc.update("INSERT IGNORE INTO fee_records(household_id,campaign_id,amount_due,amount_paid,status) VALUES(?,?,?,0,'UNPAID')",householdId,campaignId,due); }
    public List<Map<String,Object>> householdReceivables(String keyword,String status) {
        String sql="SELECT fr.id,h.household_code AS householdCode,h.owner_name AS ownerName,h.phone,a.apartment_code AS apartmentCode,fc.id AS campaignId,fc.campaign_name AS campaignName,fc.billing_month AS billingMonth,fc.billing_year AS billingYear,ft.fee_name AS feeName,ft.category,fr.amount_due AS amountDue,fr.amount_paid AS amountPaid,fr.amount_due-fr.amount_paid AS amountRemaining,fr.status FROM fee_records fr JOIN households h ON h.id=fr.household_id JOIN apartments a ON a.id=h.apartment_id JOIN fee_campaigns fc ON fc.id=fr.campaign_id JOIN fee_types ft ON ft.id=fc.fee_type_id WHERE (? IS NULL OR ?='' OR LOWER(h.household_code) LIKE LOWER(?) OR LOWER(h.owner_name) LIKE LOWER(?) OR LOWER(a.apartment_code) LIKE LOWER(?)) AND (?='ALL' OR fr.status=?) ORDER BY h.household_code,fc.billing_year DESC,fc.billing_month DESC";
        String k=keyword==null?null:"%"+keyword.trim()+"%"; return jdbc.queryForList(sql,k,k,k,k,k,status,status);
    }
    public Map<String,Object> record(long id) { return jdbc.queryForMap("SELECT fr.*,h.owner_name AS ownerName,fc.status AS campaignStatus FROM fee_records fr JOIN households h ON h.id=fr.household_id JOIN fee_campaigns fc ON fc.id=fr.campaign_id WHERE fr.id=? FOR UPDATE",id); }
    public long addPayment(long recordId,BigDecimal amount,String method,String payer,String note,Long userId) { jdbc.update("INSERT INTO payments(fee_record_id,amount,payment_method,payer_name,note,created_by) VALUES(?,?,?,?,?,?)",recordId,amount,method,payer,note,userId); return jdbc.queryForObject("SELECT LAST_INSERT_ID()",Long.class); }
    public Map<String,Object> payment(long id) { return jdbc.queryForMap("SELECT p.id AS paymentId,p.fee_record_id AS feeRecordId,p.amount AS paymentAmount,p.payment_date AS paymentDate,p.payment_method AS paymentMethod,p.payer_name AS payerName,p.note,p.created_by AS createdBy,u.username AS createdByUsername FROM payments p LEFT JOIN users u ON u.id=p.created_by WHERE p.id=?",id); }
    public List<Map<String,Object>> paymentHistory(String keyword,String fromDate,String toDate,String method,Long campaignId,Long householdId,String apartmentCode) {
        StringBuilder sql = new StringBuilder("SELECT p.id AS paymentId,p.fee_record_id AS feeRecordId,h.household_code AS householdCode,a.apartment_code AS apartmentCode,h.owner_name AS ownerName,fc.campaign_name AS campaignName,ft.fee_name AS feeName,ft.category,fc.billing_month AS billingMonth,fc.billing_year AS billingYear,p.amount AS paymentAmount,p.payment_method AS paymentMethod,p.payer_name AS payerName,p.payment_date AS paymentDate,p.note,u.username AS createdByUsername FROM payments p JOIN fee_records fr ON fr.id=p.fee_record_id JOIN households h ON h.id=fr.household_id JOIN apartments a ON a.id=h.apartment_id JOIN fee_campaigns fc ON fc.id=fr.campaign_id JOIN fee_types ft ON ft.id=fc.fee_type_id LEFT JOIN users u ON u.id=p.created_by WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) { sql.append(" AND (LOWER(h.household_code) LIKE ? OR LOWER(a.apartment_code) LIKE ? OR LOWER(h.owner_name) LIKE ? OR LOWER(fc.campaign_name) LIKE ?)"); String k="%"+keyword.trim().toLowerCase()+"%"; params.add(k);params.add(k);params.add(k);params.add(k); }
        if (fromDate != null && !fromDate.isBlank()) { sql.append(" AND p.payment_date >= ?"); params.add(fromDate+" 00:00:00"); }
        if (toDate != null && !toDate.isBlank()) { sql.append(" AND p.payment_date < DATE_ADD(?, INTERVAL 1 DAY)"); params.add(toDate); }
        if (method != null && !method.isBlank() && !"ALL".equalsIgnoreCase(method)) { sql.append(" AND p.payment_method=?"); params.add(method.toUpperCase()); }
        if (campaignId != null) { sql.append(" AND fr.campaign_id=?"); params.add(campaignId); }
        if (householdId != null) { sql.append(" AND fr.household_id=?"); params.add(householdId); }
        if (apartmentCode != null && !apartmentCode.isBlank()) { sql.append(" AND LOWER(a.apartment_code)=LOWER(?)"); params.add(apartmentCode.trim()); }
        sql.append(" ORDER BY p.payment_date DESC,p.id DESC LIMIT 1000");
        return jdbc.queryForList(sql.toString(), params.toArray());
    }
    public List<Map<String, Object>> recordPayments(long recordId) {
        String sql = "SELECT p.id AS paymentId,p.fee_record_id AS feeRecordId,h.household_code AS householdCode,a.apartment_code AS apartmentCode,h.owner_name AS ownerName,fc.campaign_name AS campaignName,ft.fee_name AS feeName,fc.billing_month AS billingMonth,fc.billing_year AS billingYear,p.amount AS paymentAmount,p.payment_method AS paymentMethod,p.payer_name AS payerName,p.payment_date AS paymentDate,p.note,u.username AS createdByUsername "
                + "FROM payments p JOIN fee_records fr ON fr.id=p.fee_record_id JOIN households h ON h.id=fr.household_id JOIN apartments a ON a.id=h.apartment_id JOIN fee_campaigns fc ON fc.id=fr.campaign_id JOIN fee_types ft ON ft.id=fc.fee_type_id LEFT JOIN users u ON u.id=p.created_by WHERE p.fee_record_id=? ORDER BY p.payment_date DESC,p.id DESC";
        return jdbc.queryForList(sql, recordId);
    }
    public Map<String,Object> paymentTotals(String keyword,String fromDate,String toDate,String method,Long campaignId,Long householdId,String apartmentCode) {
        List<Map<String,Object>> rows = paymentHistory(keyword,fromDate,toDate,method,campaignId,householdId,apartmentCode);
        BigDecimal total=BigDecimal.ZERO; long cash=0, transfer=0;
        for (Map<String,Object> row: rows) { total=total.add((BigDecimal) row.get("paymentAmount")); if("CASH".equals(row.get("paymentMethod"))) cash++; if("BANK_TRANSFER".equals(row.get("paymentMethod"))) transfer++; }
        return Map.of("transactionCount",rows.size(),"totalAmount",total,"cashCount",cash,"bankTransferCount",transfer);
    }
    public void updateRecord(long id,BigDecimal paid,String status) { jdbc.update("UPDATE fee_records SET amount_paid=?,status=? WHERE id=?",paid,status,id); }
}