package vn.bluemoon.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import vn.bluemoon.tenant.TenantContext;

@SuppressWarnings({"rawtypes", "unchecked"})
@Repository
public class ReportRepository {

    private final JdbcTemplate jdbcTemplate;

    public ReportRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map getApartmentStats() {
        Long buildingId = TenantContext.currentBuildingId();
        String sql = """
            SELECT
                COUNT(*) AS totalApartments,
                COALESCE(SUM(CASE WHEN status = 'OCCUPIED' THEN 1 ELSE 0 END), 0) AS occupiedApartments,
                COALESCE(SUM(CASE WHEN status = 'VACANT' THEN 1 ELSE 0 END), 0) AS vacantApartments,
                COALESCE(SUM(CASE WHEN status = 'MAINTENANCE' THEN 1 ELSE 0 END), 0) AS maintenanceApartments
            FROM apartments WHERE (? IS NULL OR building_id = ?)
            """;
        return jdbcTemplate.queryForMap(sql, buildingId, buildingId);
    }

    public Map getResidentStats() {
        Long buildingId = TenantContext.currentBuildingId();
        String sql = """
            SELECT
                (SELECT COUNT(*) FROM households WHERE status = 'ACTIVE' AND (? IS NULL OR building_id = ?)) AS totalHouseholds,
                COUNT(*) AS totalResidents,
                COALESCE(SUM(CASE WHEN residence_status = 'THUONG_TRU' THEN 1 ELSE 0 END), 0) AS thuongTruCount,
                COALESCE(SUM(CASE WHEN residence_status = 'TAM_TRU' THEN 1 ELSE 0 END), 0) AS tamTruCount,
                COALESCE(SUM(CASE WHEN residence_status = 'TAM_VANG' THEN 1 ELSE 0 END), 0) AS tamVangCount,
                (SELECT COUNT(*) FROM vehicles WHERE status = 'ACTIVE' AND (? IS NULL OR building_id = ?)) AS totalVehicles
            FROM residents WHERE (? IS NULL OR building_id = ?)
            """;
        return jdbcTemplate.queryForMap(sql, buildingId, buildingId, buildingId, buildingId, buildingId, buildingId);
    }

    public Map getOverallFeeStats() {
        Long buildingId = TenantContext.currentBuildingId();
        String sql = """
            SELECT
                COALESCE(SUM(amount_due), 0) AS totalAmountDue,
                COALESCE(SUM(amount_paid), 0) AS totalAmountPaid,
                COALESCE(SUM(amount_due - amount_paid), 0) AS totalAmountRemaining,
                COALESCE(SUM(CASE WHEN fr.status = 'PAID' THEN 1 ELSE 0 END), 0) AS paidRecords,
                COALESCE(SUM(CASE WHEN fr.status = 'PARTIAL' THEN 1 ELSE 0 END), 0) AS partialRecords,
                COALESCE(SUM(CASE WHEN fr.status = 'UNPAID' THEN 1 ELSE 0 END), 0) AS unpaidRecords
            FROM fee_records fr
            JOIN fee_campaigns fc ON fc.id=fr.campaign_id AND fc.building_id=fr.building_id
            JOIN fee_types ft ON ft.id=fc.fee_type_id AND ft.building_id=fc.building_id
            WHERE ft.category='MANDATORY' AND (? IS NULL OR fr.building_id = ?)
            """;
        return jdbcTemplate.queryForMap(sql, buildingId, buildingId);
    }

    public Map getVoluntaryContributionStats() {
        Long buildingId = TenantContext.currentBuildingId();
        String sql = FeeManagementRepository.CONTRIBUTIONS + "SELECT COALESCE(SUM(amount),0) AS totalAmount,COUNT(*) AS contributionCount FROM contributions WHERE (? IS NULL OR building_id=?)";
        return jdbcTemplate.queryForMap(sql, buildingId, buildingId);
    }

    public List getRecentPayments(int limit) {
        Long buildingId = TenantContext.currentBuildingId();
        String sql = """
            SELECT
                p.id,
                a.apartment_code AS apartmentCode,
                h.owner_name AS ownerName,
                fc.campaign_name AS campaignName,
                p.amount,
                p.payment_method AS paymentMethod,
                p.payer_name AS payerName,
                p.payment_date AS paymentDate
            FROM payments p
            JOIN fee_records fr ON p.fee_record_id = fr.id AND fr.building_id = p.building_id
            JOIN households h ON fr.household_id = h.id AND h.building_id = fr.building_id
            JOIN apartments a ON h.apartment_id = a.id AND a.building_id = h.building_id
            JOIN fee_campaigns fc ON fr.campaign_id = fc.id AND fc.building_id = fr.building_id
            WHERE (? IS NULL OR p.building_id = ?)
            ORDER BY p.payment_date DESC, p.id DESC
            LIMIT ?
            """;
        return jdbcTemplate.queryForList(sql, buildingId, buildingId, limit);
    }

    public List searchApartments(String keyword, String status) {
        StringBuilder sql = new StringBuilder("""
            SELECT
                a.id,
                a.apartment_code AS apartmentCode,
                a.floor,
                a.area,
                a.room_type AS roomType,
                a.status,
                h.household_code AS householdCode,
                h.owner_name AS ownerName,
                h.phone AS ownerPhone
            FROM apartments a
            LEFT JOIN households h ON h.apartment_id = a.id AND h.status = 'ACTIVE'
            WHERE 1=1
            """);
        List params = new ArrayList();
        Long buildingId = TenantContext.currentBuildingId();
        if (buildingId != null) { sql.append(" AND a.building_id=?"); params.add(buildingId); }

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(a.apartment_code) LIKE ? OR LOWER(h.owner_name) LIKE ? OR LOWER(h.household_code) LIKE ?)");
            String kw = "%" + keyword.trim().toLowerCase() + "%";
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append(" AND a.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        sql.append(" ORDER BY a.floor ASC, a.apartment_code ASC");
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }

    public List searchHouseholds(String keyword, String status) {
        StringBuilder sql = new StringBuilder("""
            SELECT
                h.id,
                h.household_code AS householdCode,
                a.apartment_code AS apartmentCode,
                h.owner_name AS ownerName,
                h.phone,
                h.move_in_date AS moveInDate,
                h.status,
                (SELECT COUNT(*) FROM residents r WHERE r.household_id = h.id) AS memberCount,
                (SELECT COUNT(*) FROM vehicles v WHERE v.household_id = h.id AND v.status = 'ACTIVE') AS vehicleCount
            FROM households h
            JOIN apartments a ON h.apartment_id = a.id
            WHERE 1=1
            """);
        List params = new ArrayList();
        Long buildingId = TenantContext.currentBuildingId();
        if (buildingId != null) { sql.append(" AND h.building_id=? AND a.building_id=?"); params.add(buildingId); params.add(buildingId); }

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(h.household_code) LIKE ? OR LOWER(h.owner_name) LIKE ? OR LOWER(a.apartment_code) LIKE ? OR h.phone LIKE ?)");
            String kw = "%" + keyword.trim().toLowerCase() + "%";
            params.add(kw);
            params.add(kw);
            params.add(kw);
            params.add("%" + keyword.trim() + "%");
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append(" AND h.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        sql.append(" ORDER BY h.household_code ASC");
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }

    public List searchResidents(String keyword, String status) {
        StringBuilder sql = new StringBuilder("""
            SELECT
                r.id,
                r.full_name AS fullName,
                r.date_of_birth AS dateOfBirth,
                r.gender,
                r.cccd,
                r.relation_to_owner AS relationToOwner,
                r.residence_status AS residenceStatus,
                r.phone,
                h.household_code AS householdCode,
                a.apartment_code AS apartmentCode
            FROM residents r
            JOIN households h ON r.household_id = h.id
            JOIN apartments a ON h.apartment_id = a.id
            WHERE 1=1
            """);
        List params = new ArrayList();
        Long buildingId = TenantContext.currentBuildingId();
        if (buildingId != null) { sql.append(" AND r.building_id=? AND h.building_id=? AND a.building_id=?"); params.add(buildingId); params.add(buildingId); params.add(buildingId); }

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(r.full_name) LIKE ? OR r.cccd LIKE ? OR r.phone LIKE ? OR LOWER(a.apartment_code) LIKE ?)");
            String kw = "%" + keyword.trim().toLowerCase() + "%";
            String rawKw = "%" + keyword.trim() + "%";
            params.add(kw);
            params.add(rawKw);
            params.add(rawKw);
            params.add(kw);
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append(" AND r.residence_status = ? ");
            params.add(status.trim().toUpperCase());
        }
        sql.append(" ORDER BY a.apartment_code ASC, r.id ASC");
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }

    public List searchFeeRecords(String keyword, String status) {
        StringBuilder sql = new StringBuilder("""
            SELECT
                fr.id,
                a.apartment_code AS apartmentCode,
                h.household_code AS householdCode,
                h.owner_name AS ownerName,
                fc.campaign_name AS campaignName,
                ft.fee_name AS feeName,
                ft.category,
                fc.billing_month AS billingMonth,
                fc.billing_year AS billingYear,
                fr.amount_due AS amountDue,
                fr.amount_paid AS amountPaid,
                (fr.amount_due - fr.amount_paid) AS amountRemaining,
                fr.status
            FROM fee_records fr
            JOIN households h ON fr.household_id = h.id
            JOIN apartments a ON h.apartment_id = a.id
            JOIN fee_campaigns fc ON fr.campaign_id = fc.id
            JOIN fee_types ft ON fc.fee_type_id = ft.id
            WHERE 1=1
            """);
        List params = new ArrayList();
        Long buildingId = TenantContext.currentBuildingId();
        if (buildingId != null) { sql.append(" AND fr.building_id=? AND fc.building_id=? AND ft.building_id=? AND h.building_id=? AND a.building_id=?"); params.add(buildingId); params.add(buildingId); params.add(buildingId); params.add(buildingId); params.add(buildingId); }

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(a.apartment_code) LIKE ? OR LOWER(h.owner_name) LIKE ? OR LOWER(fc.campaign_name) LIKE ? OR LOWER(ft.fee_name) LIKE ?)");
            String kw = "%" + keyword.trim().toLowerCase() + "%";
            params.add(kw);
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append(" AND fr.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        sql.append(" ORDER BY fc.billing_year DESC, fc.billing_month DESC, a.apartment_code ASC");
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }

    public List getCampaignStatistics(Integer month, Integer year, String category, String status,
                                      Long campaignId, String householdCode, String apartmentCode) {
        StringBuilder sql = new StringBuilder("""
            SELECT
                fc.id AS campaignId,
                fc.campaign_name AS campaignName,
                ft.fee_name AS feeName,
                ft.category,
                fc.billing_month AS billingMonth,
                fc.billing_year AS billingYear,
                fc.due_date AS dueDate,
                fc.status AS campaignStatus,
                COUNT(fr.id) AS totalHouseholds,
                COALESCE(SUM(CASE WHEN fr.status = 'PAID' THEN 1 ELSE 0 END), 0) AS paidHouseholds,
                COALESCE(SUM(CASE WHEN fr.status = 'PARTIAL' THEN 1 ELSE 0 END), 0) AS partialHouseholds,
                COALESCE(SUM(CASE WHEN fr.status = 'UNPAID' THEN 1 ELSE 0 END), 0) AS unpaidHouseholds,
                COALESCE(SUM(fr.amount_due), 0) AS totalDue,
                COALESCE(SUM(fr.amount_paid), 0) AS totalPaid,
                COALESCE(SUM(fr.amount_due - fr.amount_paid), 0) AS totalRemaining
            FROM fee_campaigns fc
            JOIN fee_types ft ON fc.fee_type_id = ft.id
            LEFT JOIN fee_records fr ON fr.campaign_id = fc.id
            WHERE 1=1
            """);
        List params = new ArrayList();
        Long buildingId = TenantContext.currentBuildingId();
        if (buildingId != null) { sql.append(" AND fc.building_id=? AND ft.building_id=? AND (fr.building_id IS NULL OR fr.building_id=?)"); params.add(buildingId); params.add(buildingId); params.add(buildingId); }

        if (month != null) {
            sql.append(" AND fc.billing_month = ? ");
            params.add(month);
        }
        if (year != null) {
            sql.append(" AND fc.billing_year = ? ");
            params.add(year);
        }
        if (campaignId != null) { sql.append(" AND fc.id = ? "); params.add(campaignId); }
        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
            sql.append(" AND ft.category = ? ");
            params.add(category.trim().toUpperCase());
        }

        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append(" AND fr.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        if (householdCode != null && !householdCode.isBlank()) { sql.append(" AND fr.household_id IN (SELECT h2.id FROM households h2 WHERE LOWER(h2.household_code)=LOWER(?)) "); params.add(householdCode.trim()); }
        if (apartmentCode != null && !apartmentCode.isBlank()) { sql.append(" AND fr.household_id IN (SELECT h3.id FROM households h3 JOIN apartments a3 ON a3.id=h3.apartment_id WHERE LOWER(a3.apartment_code)=LOWER(?)) "); params.add(apartmentCode.trim()); }
        sql.append("""
            GROUP BY fc.id, fc.campaign_name, ft.fee_name, ft.category,
                     fc.billing_month, fc.billing_year, fc.due_date, fc.status
            ORDER BY fc.billing_year DESC, fc.billing_month DESC, fc.id ASC
            """);
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }

    public List getHouseholdFeeDetails(Integer month, Integer year, String category, String status,
                                       Long campaignId, String householdCode, String apartmentCode) {
        StringBuilder sql = new StringBuilder("""
            SELECT
                fr.id,
                a.apartment_code AS apartmentCode,
                h.household_code AS householdCode,
                h.owner_name AS ownerName,
                h.phone,
                fc.campaign_name AS campaignName,
                ft.category,
                fc.billing_month AS billingMonth,
                fc.billing_year AS billingYear,
                fr.amount_due AS amountDue,
                fr.amount_paid AS amountPaid,
                (fr.amount_due - fr.amount_paid) AS amountRemaining,
                fr.status
            FROM fee_records fr
            JOIN households h ON fr.household_id = h.id
            JOIN apartments a ON h.apartment_id = a.id
            JOIN fee_campaigns fc ON fr.campaign_id = fc.id
            JOIN fee_types ft ON fc.fee_type_id = ft.id
            WHERE 1=1
            """);
        List params = new ArrayList();
        Long buildingId = TenantContext.currentBuildingId();
        if (buildingId != null) { sql.append(" AND fr.building_id=? AND h.building_id=? AND a.building_id=? AND fc.building_id=? AND ft.building_id=?"); for (int i=0;i<5;i++) params.add(buildingId); }

        if (month != null) {
            sql.append(" AND fc.billing_month = ? ");
            params.add(month);
        }
        if (year != null) {
            sql.append(" AND fc.billing_year = ? ");
            params.add(year);
        }
        if (campaignId != null) { sql.append(" AND fc.id = ? "); params.add(campaignId); }
        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
            sql.append(" AND ft.category = ? ");
            params.add(category.trim().toUpperCase());
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append(" AND fr.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        if (householdCode != null && !householdCode.isBlank()) { sql.append(" AND LOWER(h.household_code)=LOWER(?) "); params.add(householdCode.trim()); }
        if (apartmentCode != null && !apartmentCode.isBlank()) { sql.append(" AND LOWER(a.apartment_code)=LOWER(?) "); params.add(apartmentCode.trim()); }

        sql.append(" ORDER BY fc.billing_year DESC, fc.billing_month DESC, a.apartment_code ASC");
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }

    public BigDecimal toBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal) return (BigDecimal) val;
        return new BigDecimal(val.toString());
    }

    public List<Map<String, Object>> exportFeeRows(List<Long> campaignIds, Integer month, Integer year) {
        StringBuilder sql = new StringBuilder("""
            SELECT h.owner_name AS ownerName, a.apartment_code AS apartmentCode, a.floor,
                   fc.id AS campaignId, ft.fee_name AS feeName, fr.amount_due AS amountDue
            FROM fee_records fr
            JOIN households h ON h.id = fr.household_id
            JOIN apartments a ON a.id = h.apartment_id
            JOIN fee_campaigns fc ON fc.id = fr.campaign_id
            JOIN fee_types ft ON ft.id = fc.fee_type_id
            WHERE fc.id IN (""");
        List<Object> params = new ArrayList<>();
        sql.append(String.join(",", campaignIds.stream().map(id -> "?").toList())).append(")");
        params.addAll(campaignIds);
        if (month != null) { sql.append(" AND fc.billing_month=?"); params.add(month); }
        if (year != null) { sql.append(" AND fc.billing_year=?"); params.add(year); }
        Long buildingId = TenantContext.currentBuildingId();
        if (buildingId != null) {
            sql.append(" AND fr.building_id=? AND fc.building_id=? AND ft.building_id=? AND h.building_id=? AND a.building_id=?");
            params.add(buildingId); params.add(buildingId); params.add(buildingId); params.add(buildingId); params.add(buildingId);
        }
        sql.append(" ORDER BY a.floor ASC, a.apartment_code ASC, fc.id ASC");
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }

    public List<Map<String,Object>> exportPaymentRows(List<Long> campaignIds,Integer month,Integer year) {
        StringBuilder sql=new StringBuilder("""
            SELECT p.id AS paymentId,h.household_code AS householdCode,a.apartment_code AS apartmentCode,
                   h.owner_name AS ownerName,p.payer_name AS payerName,ft.fee_name AS feeName,
                   fc.campaign_name AS campaignName,fc.billing_month AS billingMonth,fc.billing_year AS billingYear,
                   p.amount AS paymentAmount,p.payment_method AS paymentMethod,p.payment_date AS paymentDate,
                   u.username AS createdByUsername,p.note
            FROM payments p
            JOIN fee_records fr ON fr.id=p.fee_record_id
            JOIN households h ON h.id=fr.household_id
            JOIN apartments a ON a.id=h.apartment_id
            JOIN fee_campaigns fc ON fc.id=fr.campaign_id
            JOIN fee_types ft ON ft.id=fc.fee_type_id
            LEFT JOIN users u ON u.id=p.created_by
            WHERE fc.id IN (""");
        List<Object> params=new ArrayList<>();
        sql.append(String.join(",",campaignIds.stream().map(id -> "?").toList())).append(")"); params.addAll(campaignIds);
        if(month!=null) { sql.append(" AND fc.billing_month=?"); params.add(month); }
        if(year!=null) { sql.append(" AND fc.billing_year=?"); params.add(year); }
        Long buildingId=TenantContext.currentBuildingId();
        if(buildingId!=null) {
            sql.append(" AND p.building_id=? AND fr.building_id=? AND fc.building_id=? AND ft.building_id=? AND h.building_id=? AND a.building_id=?");
            for(int i=0;i<6;i++) params.add(buildingId);
        }
        sql.append(" ORDER BY p.payment_date DESC,p.id DESC");
        return jdbcTemplate.queryForList(sql.toString(),params.toArray());
    }

    public List<Map<String, Object>> exportCampaigns(List<Long> campaignIds, Integer month, Integer year) {
        StringBuilder sql = new StringBuilder("SELECT fc.id, fc.billing_month AS billingMonth, fc.billing_year AS billingYear, ft.fee_name AS feeName FROM fee_campaigns fc JOIN fee_types ft ON ft.id=fc.fee_type_id WHERE fc.id IN (");
        List<Object> params = new ArrayList<>();
        sql.append(String.join(",", campaignIds.stream().map(id -> "?").toList())).append(")");
        params.addAll(campaignIds);
        if (month != null) { sql.append(" AND fc.billing_month=?"); params.add(month); }
        if (year != null) { sql.append(" AND fc.billing_year=?"); params.add(year); }
        Long buildingId = TenantContext.currentBuildingId();
        if (buildingId != null) { sql.append(" AND fc.building_id=? AND ft.building_id=?"); params.add(buildingId); params.add(buildingId); }
        sql.append(" ORDER BY fc.billing_year, fc.billing_month, fc.id");
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }
}