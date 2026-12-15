package vn.bluemoon.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import vn.bluemoon.tenant.TenantContext;
import vn.bluemoon.exception.BusinessException;

@Repository
public class FeeManagementRepository {
    private final JdbcTemplate jdbc;

    public FeeManagementRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    private Long writeBuildingId() {
        Long buildingId=TenantContext.currentBuildingId();
        if(buildingId!=null) return buildingId;
        if(!TenantContext.isCurrentSuperAdmin()) throw new IllegalStateException("Tài khoản chưa được gắn với chung cư.");
        Long defaultBuilding=jdbc.query("SELECT id FROM buildings WHERE code='DEFAULT' ORDER BY id LIMIT 1",rs->rs.next()?rs.getLong(1):null);
        if(defaultBuilding==null) throw new IllegalStateException("Không tìm thấy chung cư mặc định để lưu dữ liệu.");
        return defaultBuilding;
    }
    private String tenantWhere(String alias) { Long buildingId=TenantContext.currentBuildingId(); return buildingId==null?"":" AND "+alias+".building_id="+buildingId; }
    public void lockType(long id) { jdbc.queryForMap("SELECT id FROM fee_types WHERE id=?"+tenantWhere("fee_types")+" FOR UPDATE",id); }
    public void lockCampaign(long id) { jdbc.queryForMap("SELECT id FROM fee_campaigns WHERE id=?"+tenantWhere("fee_campaigns")+" FOR UPDATE",id); }
    public int recordCount(long id) { return jdbc.queryForObject("SELECT COUNT(*) FROM fee_records WHERE campaign_id=?"+tenantWhere("fee_records"),Integer.class,id); }
    public long actor(String username) { return jdbc.queryForObject("SELECT id FROM users WHERE username=? AND is_active=TRUE",Long.class,username); }

    public List<Map<String, Object>> feeTypes() { return jdbc.queryForList("SELECT * FROM fee_types WHERE 1=1"+tenantWhere("fee_types")+" ORDER BY id DESC"); }
    public Map<String, Object> feeType(long id) { return jdbc.queryForMap("SELECT * FROM fee_types WHERE id = ?"+tenantWhere("fee_types"), id); }
    public int feeCodeCount(String code, Long exceptId) {
        return exceptId == null ? jdbc.queryForObject("SELECT COUNT(*) FROM fee_types WHERE fee_code = ?"+tenantWhere("fee_types"), Integer.class, code)
                : jdbc.queryForObject("SELECT COUNT(*) FROM fee_types WHERE fee_code = ? AND id <> ?"+tenantWhere("fee_types"), Integer.class, code, exceptId);
    }
    public long insertFeeType(String code, String name, String category, BigDecimal price, String unit, String period, String description) {
        Long buildingId=writeBuildingId();
        jdbc.update("INSERT INTO fee_types(building_id,fee_code,fee_name,category,unit_price,unit,billing_period,description) VALUES(?,?,?,?,?,?,?,?)", buildingId,code,name,category,price,unit,period,description);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }
    // Older donations were ordinary payments. Read the actual receipts, never their amount_due.
    static final String CONTRIBUTIONS = """
        WITH contributions AS (
            SELECT id,building_id,fee_type_id,household_id,resident_id,amount,note,created_at,payer_name
            FROM voluntary_contributions
            UNION ALL
            SELECT -p.id,p.building_id,fc.fee_type_id,fr.household_id,NULL,p.amount,p.note,p.payment_date,p.payer_name
            FROM payments p
            JOIN fee_records fr ON fr.id=p.fee_record_id AND fr.building_id=p.building_id
            JOIN fee_campaigns fc ON fc.id=fr.campaign_id AND fc.building_id=fr.building_id
            JOIN fee_types ft ON ft.id=fc.fee_type_id AND ft.building_id=fc.building_id
            WHERE ft.category='VOLUNTARY'
        )
        """;
    public List<Map<String,Object>> voluntaryContributions() {
        Long buildingId=TenantContext.currentBuildingId();
        return jdbc.queryForList(CONTRIBUTIONS+"""
            SELECT vc.id,vc.amount,vc.note,vc.created_at AS createdAt,ft.fee_name AS feeName,
                   h.household_code AS householdCode,h.owner_name AS ownerName,COALESCE(vc.payer_name,r.full_name) AS residentName
            FROM contributions vc
            JOIN households h ON h.id=vc.household_id AND h.building_id=vc.building_id
            JOIN fee_types ft ON ft.id=vc.fee_type_id AND ft.building_id=vc.building_id
            LEFT JOIN residents r ON r.id=vc.resident_id AND r.building_id=vc.building_id
            WHERE (? IS NULL OR vc.building_id=?) ORDER BY vc.created_at DESC,vc.id DESC
            """,buildingId,buildingId);
    }
    public List<Map<String,Object>> voluntaryContributionTotals() {
        Long buildingId=TenantContext.currentBuildingId();
        return jdbc.queryForList(CONTRIBUTIONS+"""
            SELECT ft.id AS feeTypeId,ft.fee_name AS feeName,COALESCE(SUM(vc.amount),0) AS totalAmount,COUNT(vc.id) AS contributionCount
            FROM fee_types ft LEFT JOIN contributions vc ON vc.fee_type_id=ft.id AND vc.building_id=ft.building_id
            WHERE ft.category='VOLUNTARY' AND (? IS NULL OR ft.building_id=?) GROUP BY ft.id,ft.fee_name ORDER BY ft.fee_name
            """,buildingId,buildingId);
    }
    public List<Map<String,Object>> paymentMembersForHousehold(long householdId) {
        return jdbc.queryForList("""
            SELECT r.id,r.full_name AS fullName,r.relation_to_owner AS relationToOwner
            FROM residents r JOIN households h ON h.id=r.household_id AND h.building_id=r.building_id
            WHERE h.id=?
            """+tenantWhere("h")+" ORDER BY (r.relation_to_owner='Chủ hộ') DESC,r.full_name,r.id",householdId);
    }
    public void addVoluntaryContribution(long type,long household,long resident,BigDecimal amount,String note) {
        int rows=jdbc.update("""
            INSERT INTO voluntary_contributions(building_id,fee_type_id,household_id,resident_id,payer_name,amount,note)
            SELECT ft.building_id,ft.id,h.id,r.id,r.full_name,?,?
            FROM fee_types ft JOIN households h ON h.building_id=ft.building_id
            JOIN residents r ON r.household_id=h.id AND r.building_id=h.building_id
            WHERE ft.id=? AND h.id=? AND r.id=? AND ft.category='VOLUNTARY'
            """+tenantWhere("ft"),amount,note,type,household,resident);
        if(rows!=1) throw new BusinessException("Vui lòng chọn thành viên thuộc đúng hộ và cùng chung cư với quỹ.");
    }
    public void updateFeeType(long id, String code, String name, String category, BigDecimal price, String unit, String period, String description) {
        jdbc.update("UPDATE fee_types SET fee_code=?,fee_name=?,category=?,unit_price=?,unit=?,billing_period=?,description=? WHERE id=?"+tenantWhere("fee_types"), code,name,category,price,unit,period,description,id);
    }
    public int feeTypeUsage(long id) { return jdbc.queryForObject("SELECT (SELECT COUNT(*) FROM fee_campaigns WHERE fee_type_id=?"+tenantWhere("fee_campaigns")+")+(SELECT COUNT(*) FROM voluntary_contributions WHERE fee_type_id=?"+tenantWhere("voluntary_contributions")+")",Integer.class,id,id); }
    public void deleteFeeType(long id) { jdbc.update("DELETE FROM fee_types WHERE id=?"+tenantWhere("fee_types"), id); }

    private static final String CAMPAIGN_DETAILS = """
        SELECT fc.*,ft.fee_code AS feeCode,ft.fee_name AS feeName,ft.category,
               COALESCE(fc.rate_price,ft.unit_price) AS unitPrice,COALESCE(fc.rate_unit,ft.unit) AS unit
        FROM fee_campaigns fc JOIN fee_types ft ON ft.id=fc.fee_type_id AND ft.building_id=fc.building_id
        """;
    public List<Map<String, Object>> campaigns() { return jdbc.queryForList(CAMPAIGN_DETAILS+" WHERE 1=1"+tenantWhere("fc")+" ORDER BY fc.billing_year DESC,fc.billing_month DESC,fc.id DESC"); }
    public List<Map<String,Object>> mandatoryCampaigns() {
        return jdbc.queryForList("""
            SELECT fc.id,fc.campaign_name AS campaignName,ft.fee_name AS feeName,
                   fc.billing_month AS billingMonth,fc.billing_year AS billingYear,
                   COALESCE(fc.rate_price,ft.unit_price) AS unitPrice,COALESCE(fc.rate_unit,ft.unit) AS unit
            FROM fee_campaigns fc JOIN fee_types ft ON ft.id=fc.fee_type_id AND ft.building_id=fc.building_id
            WHERE fc.status='OPEN' AND ft.category='MANDATORY'
            """+tenantWhere("fc")+" ORDER BY fc.billing_year DESC,fc.billing_month DESC,fc.id DESC");
    }
    public Map<String, Object> campaign(long id) { return jdbc.queryForMap(CAMPAIGN_DETAILS+" WHERE fc.id=?"+tenantWhere("fc"), id); }
    public int campaignPeriodCount(long feeTypeId, int month, int year, Long exceptId) {
        return exceptId == null ? jdbc.queryForObject("SELECT COUNT(*) FROM fee_campaigns WHERE fee_type_id=? AND billing_month=? AND billing_year=?"+tenantWhere("fee_campaigns"), Integer.class, feeTypeId,month,year)
                : jdbc.queryForObject("SELECT COUNT(*) FROM fee_campaigns WHERE fee_type_id=? AND billing_month=? AND billing_year=? AND id<>?"+tenantWhere("fee_campaigns"), Integer.class, feeTypeId,month,year,exceptId);
    }
    public long insertCampaign(String name,long type,int month,int year,Date due) {
        int rows=jdbc.update("""
            INSERT INTO fee_campaigns(building_id,campaign_name,fee_type_id,billing_month,billing_year,due_date,status,rate_price,rate_unit)
            SELECT ft.building_id,?,ft.id,?,?,?,'OPEN',ft.unit_price,ft.unit FROM fee_types ft
            WHERE ft.id=? AND ft.category='MANDATORY'
            """+tenantWhere("ft"),name,month,year,due,type);
        if(rows!=1) throw new BusinessException("Không tìm thấy loại phí bắt buộc.");
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()",Long.class);
    }
    public void updateCampaign(long id,String name,long type,int month,int year,Date due) { jdbc.update("UPDATE fee_campaigns SET campaign_name=?,fee_type_id=?,billing_month=?,billing_year=?,due_date=? WHERE id=? AND status='OPEN'"+tenantWhere("fee_campaigns"),name,type,month,year,due,id); }
    public void closeCampaign(long id) { jdbc.update("UPDATE fee_campaigns SET status='CLOSED' WHERE id=? AND status='OPEN'"+tenantWhere("fee_campaigns"),id); }
    private static final String HOUSEHOLDS = """
            SELECT h.id,h.household_code AS householdCode,h.owner_name AS ownerName,a.apartment_code AS apartmentCode,
                   a.area,COUNT(v.id) AS vehicleCount,
                   COUNT(CASE WHEN v.vehicle_type='XE_MAY' THEN 1 END) AS motorbikeCount,
                   COUNT(CASE WHEN v.vehicle_type='O_TO' THEN 1 END) AS carCount
            FROM households h JOIN apartments a ON a.id=h.apartment_id AND a.building_id=h.building_id
            LEFT JOIN vehicles v ON v.household_id=h.id AND v.building_id=h.building_id AND v.status='ACTIVE'
            WHERE h.status='ACTIVE'
            """;
    private static final String HOUSEHOLD_ORDER = " GROUP BY h.id,h.household_code,h.owner_name,a.apartment_code,a.area ORDER BY h.household_code";
    public List<Map<String,Object>> activeHouseholds(long campaignId) {
        return jdbc.queryForList(HOUSEHOLDS+" AND h.building_id=(SELECT building_id FROM fee_campaigns WHERE id=?)"+tenantWhere("h")+HOUSEHOLD_ORDER,campaignId);
    }
    public List<Map<String,Object>> activeHouseholdChoices(Long campaignId) {
        if(campaignId==null) return jdbc.queryForList(HOUSEHOLDS+tenantWhere("h")+HOUSEHOLD_ORDER);
        return jdbc.queryForList(HOUSEHOLDS+"""
            AND h.building_id=(SELECT building_id FROM fee_campaigns WHERE id=? AND status='OPEN')
            AND NOT EXISTS (SELECT 1 FROM fee_records fr WHERE fr.household_id=h.id AND fr.campaign_id=?)
            """+tenantWhere("h")+HOUSEHOLD_ORDER,campaignId,campaignId);
    }
    public int feeRecordCount(long campaignId,long householdId) { return jdbc.queryForObject("SELECT COUNT(*) FROM fee_records WHERE campaign_id=? AND household_id=?"+tenantWhere("fee_records"),Integer.class,campaignId,householdId); }
    public void insertManualRecord(long campaignId,long householdId,BigDecimal amount) {
        int rows=jdbc.update("""
            INSERT INTO fee_records(building_id,household_id,campaign_id,amount_due,amount_paid,status)
            SELECT fc.building_id,h.id,fc.id,?,0,'UNPAID' FROM fee_campaigns fc
            JOIN households h ON h.building_id=fc.building_id AND h.status='ACTIVE'
            WHERE fc.id=? AND h.id=? AND fc.status='OPEN'
            """+tenantWhere("fc"),amount,campaignId,householdId);
        if(rows!=1) throw new BusinessException("Hãy chọn hộ đang cư trú tại chung cư của đợt thu.");
    }
    public List<Map<String,Object>> householdReceivables(String keyword,String status) {
        String sql="""
            SELECT fr.id,fr.household_id AS householdId,h.household_code AS householdCode,h.owner_name AS ownerName,h.phone,
                   a.apartment_code AS apartmentCode,fc.id AS campaignId,fc.campaign_name AS campaignName,fc.status AS campaignStatus,
                   fc.billing_month AS billingMonth,fc.billing_year AS billingYear,ft.fee_name AS feeName,ft.category,
                   fr.amount_due AS amountDue,fr.amount_paid AS amountPaid,fr.amount_due-fr.amount_paid AS amountRemaining,fr.status
            FROM fee_records fr JOIN households h ON h.id=fr.household_id AND h.building_id=fr.building_id
            JOIN apartments a ON a.id=h.apartment_id AND a.building_id=h.building_id
            JOIN fee_campaigns fc ON fc.id=fr.campaign_id AND fc.building_id=fr.building_id
            JOIN fee_types ft ON ft.id=fc.fee_type_id AND ft.building_id=fc.building_id
            WHERE ft.category='MANDATORY' AND (? IS NULL OR ?='' OR LOWER(h.household_code) LIKE LOWER(?)
                  OR LOWER(h.owner_name) LIKE LOWER(?) OR LOWER(a.apartment_code) LIKE LOWER(?)) AND (?='ALL' OR fr.status=?)
            """+tenantWhere("fr")+" ORDER BY h.household_code,fc.billing_year DESC,fc.billing_month DESC";
        String k=keyword==null?null:"%"+keyword.trim()+"%"; return jdbc.queryForList(sql,k,k,k,k,k,status,status);
    }
    public Map<String,Object> record(long id) { return jdbc.queryForMap("SELECT fr.*,h.owner_name AS ownerName,fc.status AS campaignStatus FROM fee_records fr JOIN households h ON h.id=fr.household_id JOIN fee_campaigns fc ON fc.id=fr.campaign_id WHERE fr.id=?"+tenantWhere("fr")+" FOR UPDATE",id); }
    public List<Map<String,Object>> paymentMembers(long recordId) {
        return jdbc.queryForList("SELECT r.id,r.full_name AS fullName,r.relation_to_owner AS relationToOwner,r.cccd FROM residents r JOIN fee_records fr ON fr.household_id=r.household_id AND fr.building_id=r.building_id WHERE fr.id=?"+tenantWhere("fr")+" ORDER BY CASE WHEN r.relation_to_owner='Chủ hộ' THEN 0 ELSE 1 END,r.full_name,r.id",recordId);
    }
    public Map<String,Object> paymentMember(long residentId,long householdId) {
        return jdbc.queryForMap("SELECT r.id,r.full_name FROM residents r WHERE r.id=? AND r.household_id=?"+tenantWhere("r")+" FOR UPDATE",residentId,householdId);
    }
    public long addPayment(long recordId,BigDecimal amount,String method,String payer,String note,Long userId) {
        // Derive the building from the debt, never from a client-provided value.
        int inserted=jdbc.update("INSERT INTO payments(building_id,fee_record_id,amount,payment_method,payer_name,note,created_by) SELECT fr.building_id,fr.id,?,?,?,?,? FROM fee_records fr WHERE fr.id=?"+tenantWhere("fr"),amount,method,payer,note,userId,recordId);
        if(inserted!=1) throw new EmptyResultDataAccessException(1);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()",Long.class);
    }
    public Map<String,Object> payment(long id) { return jdbc.queryForMap("SELECT p.id AS paymentId,p.fee_record_id AS feeRecordId,p.amount AS paymentAmount,p.payment_date AS paymentDate,p.payment_method AS paymentMethod,p.payer_name AS payerName,p.note,p.created_by AS createdBy,u.username AS createdByUsername FROM payments p LEFT JOIN users u ON u.id=p.created_by WHERE p.id=?"+tenantWhere("p"),id); }
    public List<Map<String,Object>> paymentHistory(String keyword,String fromDate,String toDate,String method,Long campaignId,Long householdId,String apartmentCode) {
        return paymentHistory(keyword,fromDate,toDate,method,campaignId,householdId,apartmentCode,true);
    }
    public List<Map<String,Object>> exportPayments(String keyword,String fromDate,String toDate,String method,Long campaignId,Long householdId,String apartmentCode) {
        return paymentHistory(keyword,fromDate,toDate,method,campaignId,householdId,apartmentCode,false);
    }
    private List<Map<String,Object>> paymentHistory(String keyword,String fromDate,String toDate,String method,Long campaignId,Long householdId,String apartmentCode,boolean limited) {
        String projection="p.id AS paymentId,p.fee_record_id AS feeRecordId,h.household_code AS householdCode,a.apartment_code AS apartmentCode,h.owner_name AS ownerName,fc.campaign_name AS campaignName,ft.fee_name AS feeName,ft.category,fc.billing_month AS billingMonth,fc.billing_year AS billingYear,p.amount AS paymentAmount,p.payment_method AS paymentMethod,p.payer_name AS payerName,p.payment_date AS paymentDate,p.note,u.username AS createdByUsername";
        PaymentQuery query=paymentQuery(projection,keyword,fromDate,toDate,method,campaignId,householdId,apartmentCode);
        return jdbc.queryForList(query.sql()+" ORDER BY p.payment_date DESC,p.id DESC"+(limited?" LIMIT 1000":""),query.params().toArray());
    }
    private record PaymentQuery(String sql,List<Object> params) { }
    private PaymentQuery paymentQuery(String projection,String keyword,String fromDate,String toDate,String method,Long campaignId,Long householdId,String apartmentCode) {
        StringBuilder sql = new StringBuilder("SELECT "+projection+" FROM payments p JOIN fee_records fr ON fr.id=p.fee_record_id AND fr.building_id=p.building_id JOIN households h ON h.id=fr.household_id JOIN apartments a ON a.id=h.apartment_id JOIN fee_campaigns fc ON fc.id=fr.campaign_id JOIN fee_types ft ON ft.id=fc.fee_type_id LEFT JOIN users u ON u.id=p.created_by WHERE 1=1");
        List<Object> params = new ArrayList<>();
        sql.append(tenantWhere("fr"));
        if (keyword != null && !keyword.isBlank()) { sql.append(" AND (LOWER(h.household_code) LIKE ? OR LOWER(a.apartment_code) LIKE ? OR LOWER(h.owner_name) LIKE ? OR LOWER(fc.campaign_name) LIKE ? OR LOWER(p.payer_name) LIKE ?)"); String k="%"+keyword.trim().toLowerCase(java.util.Locale.ROOT)+"%"; params.add(k);params.add(k);params.add(k);params.add(k);params.add(k); }
        if (fromDate != null && !fromDate.isBlank()) { sql.append(" AND p.payment_date >= ?"); params.add(fromDate+" 00:00:00"); }
        if (toDate != null && !toDate.isBlank()) { sql.append(" AND p.payment_date < DATE_ADD(?, INTERVAL 1 DAY)"); params.add(toDate); }
        if (method != null && !method.isBlank() && !"ALL".equalsIgnoreCase(method)) { sql.append(" AND p.payment_method=?"); params.add(method.toUpperCase()); }
        if (campaignId != null) { sql.append(" AND fr.campaign_id=?"); params.add(campaignId); }
        if (householdId != null) { sql.append(" AND fr.household_id=?"); params.add(householdId); }
        if (apartmentCode != null && !apartmentCode.isBlank()) { sql.append(" AND LOWER(a.apartment_code)=LOWER(?)"); params.add(apartmentCode.trim()); }
        return new PaymentQuery(sql.toString(),params);
    }
    public List<Map<String, Object>> recordPayments(long recordId) {
        String sql = "SELECT p.id AS paymentId,p.fee_record_id AS feeRecordId,h.household_code AS householdCode,a.apartment_code AS apartmentCode,h.owner_name AS ownerName,fc.campaign_name AS campaignName,ft.fee_name AS feeName,fc.billing_month AS billingMonth,fc.billing_year AS billingYear,p.amount AS paymentAmount,p.payment_method AS paymentMethod,p.payer_name AS payerName,p.payment_date AS paymentDate,p.note,u.username AS createdByUsername "
                + "FROM payments p JOIN fee_records fr ON fr.id=p.fee_record_id AND fr.building_id=p.building_id JOIN households h ON h.id=fr.household_id JOIN apartments a ON a.id=h.apartment_id JOIN fee_campaigns fc ON fc.id=fr.campaign_id JOIN fee_types ft ON ft.id=fc.fee_type_id LEFT JOIN users u ON u.id=p.created_by WHERE p.fee_record_id=?"+tenantWhere("fr")+" ORDER BY p.payment_date DESC,p.id DESC";
        return jdbc.queryForList(sql, recordId);
    }
    public Map<String,Object> paymentTotals(String keyword,String fromDate,String toDate,String method,Long campaignId,Long householdId,String apartmentCode) {
        String projection="COUNT(*) AS transactionCount,COALESCE(SUM(p.amount),0) AS totalAmount,COALESCE(SUM(CASE WHEN p.payment_method='CASH' THEN 1 ELSE 0 END),0) AS cashCount,COALESCE(SUM(CASE WHEN p.payment_method='BANK_TRANSFER' THEN 1 ELSE 0 END),0) AS bankTransferCount";
        PaymentQuery query=paymentQuery(projection,keyword,fromDate,toDate,method,campaignId,householdId,apartmentCode);
        return jdbc.queryForMap(query.sql(),query.params().toArray());
    }
    public void updateRecord(long id,BigDecimal paid,String status) { jdbc.update("UPDATE fee_records SET amount_paid=?,status=? WHERE id=?"+tenantWhere("fee_records"),paid,status,id); }
}