package vn.bluemoon.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Locale;

@SuppressWarnings({"rawtypes", "unchecked"})
@Repository
public class ReportRepository {
    private static String pattern(String value) {
        return "%" + value.trim().toLowerCase(Locale.ROOT).replace("!", "!!")
                .replace("%", "!%").replace("_", "!_") + "%";
    }

    private final JdbcTemplate jdbcTemplate;

    public ReportRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map getApartmentStats() {
        String sql = """
            SELECT
                COUNT(*) AS totalApartments,
                COALESCE(SUM(CASE WHEN status = 'OCCUPIED' THEN 1 ELSE 0 END), 0) AS occupiedApartments,
                COALESCE(SUM(CASE WHEN status = 'VACANT' THEN 1 ELSE 0 END), 0) AS vacantApartments,
                COALESCE(SUM(CASE WHEN status = 'MAINTENANCE' THEN 1 ELSE 0 END), 0) AS maintenanceApartments
            FROM apartments
            """;
        return jdbcTemplate.queryForMap(sql);
    }

    public Map getResidentStats() {
        String sql = """
            SELECT
                (SELECT COUNT(*) FROM households WHERE status = 'ACTIVE') AS totalHouseholds,
                COUNT(*) AS totalResidents,
                COALESCE(SUM(CASE WHEN residence_status = 'THUONG_TRU' THEN 1 ELSE 0 END), 0) AS thuongTruCount,
                COALESCE(SUM(CASE WHEN residence_status = 'TAM_TRU' THEN 1 ELSE 0 END), 0) AS tamTruCount,
                COALESCE(SUM(CASE WHEN residence_status = 'TAM_VANG' THEN 1 ELSE 0 END), 0) AS tamVangCount,
                (SELECT COUNT(*) FROM vehicles WHERE status = 'ACTIVE') AS totalVehicles
            FROM residents
            """;
        return jdbcTemplate.queryForMap(sql);
    }

    public List getRecentPayments(int limit) {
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
            JOIN fee_records fr ON p.fee_record_id = fr.id
            JOIN households h ON fr.household_id = h.id
            JOIN apartments a ON h.apartment_id = a.id
            JOIN fee_campaigns fc ON fr.campaign_id = fc.id
            ORDER BY p.payment_date DESC, p.id DESC
            LIMIT ?
            """;
        return jdbcTemplate.queryForList(sql, limit);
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

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(a.apartment_code) LIKE ? ESCAPE '!' OR LOWER(h.owner_name) LIKE ? ESCAPE '!' OR LOWER(h.household_code) LIKE ? ESCAPE '!')");
            String kw = pattern(keyword);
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

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(h.household_code) LIKE ? ESCAPE '!' OR LOWER(h.owner_name) LIKE ? ESCAPE '!' OR LOWER(a.apartment_code) LIKE ? ESCAPE '!' OR h.phone LIKE ? ESCAPE '!')");
            String kw = pattern(keyword);
            params.add(kw);
            params.add(kw);
            params.add(kw);
            params.add(kw);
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

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(r.full_name) LIKE ? ESCAPE '!' OR r.cccd LIKE ? ESCAPE '!' OR r.phone LIKE ? ESCAPE '!' OR LOWER(a.apartment_code) LIKE ? ESCAPE '!' OR LOWER(h.household_code) LIKE ? ESCAPE '!')");
            String kw = pattern(keyword);
            String rawKw = kw;
            params.add(kw);
            params.add(rawKw);
            params.add(rawKw);
            params.add(kw);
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
                GREATEST(fr.amount_due - fr.amount_paid, 0) AS amountRemaining,
                fr.status
            FROM fee_records fr
            JOIN households h ON fr.household_id = h.id
            JOIN apartments a ON h.apartment_id = a.id
            JOIN fee_campaigns fc ON fr.campaign_id = fc.id
            JOIN fee_types ft ON fc.fee_type_id = ft.id
            WHERE 1=1
            """);
        List params = new ArrayList();

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(a.apartment_code) LIKE ? ESCAPE '!' OR LOWER(h.owner_name) LIKE ? ESCAPE '!' OR LOWER(fc.campaign_name) LIKE ? ESCAPE '!' OR LOWER(ft.fee_name) LIKE ? ESCAPE '!' OR LOWER(h.household_code) LIKE ? ESCAPE '!' OR LOWER(ft.fee_code) LIKE ? ESCAPE '!')");
            String kw = pattern(keyword);
            params.add(kw);
            params.add(kw);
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

}
