package vn.bluemoon.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionTemplate;
import vn.bluemoon.exception.BusinessException;
import vn.bluemoon.security.TenantUserDetails;
import vn.bluemoon.service.FeeManagementService;
import vn.bluemoon.service.HousingService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.*;

/** Opt-in MySQL regression tests. Every fixture and mutation is rolled back. */
@EnabledIfEnvironmentVariable(named = "BLUEMOON_DB_TESTS", matches = "true")
class HouseholdPaymentDatabaseTest {
    private JdbcTemplate jdbc;
    private TransactionTemplate transaction;
    private HousingService housing;
    private FeeManagementRepository fees;
    private FeeManagementService payments;
    private ReportRepository reports;

    private record Fixture(long building, long otherBuilding, long household, long otherHousehold, long foreignHousehold,
                           long head, long member, long otherHead, long foreignHead, long endedMembership,
                           long campaign, long foreignCampaign, long record, long otherRecord, long foreignRecord,
                           String username, String apartment, String code) { }

    @BeforeEach void connect() {
        var source = new DriverManagerDataSource(
                System.getenv().getOrDefault("BLUEMOON_TEST_DB_URL", "jdbc:mysql://localhost:3306/bluemoon_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh"),
                System.getenv().getOrDefault("BLUEMOON_TEST_DB_USER", "bluemoon"),
                System.getenv("BLUEMOON_TEST_DB_PASSWORD"));
        jdbc = new JdbcTemplate(source);
        transaction = new TransactionTemplate(new DataSourceTransactionManager(source));
        housing = new HousingService(new HousingRepository(jdbc));
        fees = new FeeManagementRepository(jdbc);
        payments = new FeeManagementService(fees);
        reports = new ReportRepository(jdbc);
    }
    @AfterEach void clearTenant() { SecurityContextHolder.clearContext(); }

    private long insert(String sql, Object... args) {
        jdbc.update(sql, args);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }
    private long household(long building, String code, String owner) {
        long apartment = insert("INSERT INTO apartments(building_id,apartment_code,floor,area,status) VALUES(?,?,1,75,'OCCUPIED')", building, code);
        return insert("INSERT INTO households(building_id,household_code,apartment_id,owner_name,move_in_date) VALUES(?,?,?,?,'2024-01-01')", building, code, apartment, owner);
    }
    private long resident(long building, long household, String name, String relation) {
        long id = insert("INSERT INTO residents(building_id,household_id,full_name,date_of_birth,gender,relation_to_owner) VALUES(?,?,?,'1990-01-01','OTHER',?)", building, household, name, relation);
        insert("INSERT INTO household_members(building_id,resident_id,household_id,relation_to_owner,start_date) VALUES(?,?,?,?,'2024-01-01')", building, id, household, relation);
        return id;
    }
    private long campaign(long building, String code) {
        long type = insert("INSERT INTO fee_types(building_id,fee_code,fee_name,category,unit_price,unit) VALUES(?,?,?,'MANDATORY',100,'ho')", building, code, "Phí kiểm thử " + code);
        return insert("INSERT INTO fee_campaigns(building_id,campaign_name,fee_type_id,billing_month,billing_year,due_date) VALUES(?,?,?,12,2026,'2026-12-31')", building, code, type);
    }
    private long debt(long building, long household, long campaign) {
        return insert("INSERT INTO fee_records(building_id,household_id,campaign_id,amount_due) VALUES(?,?,?,100)", building, household, campaign);
    }
    private Fixture fixture() {
        String code = "REG" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        long building = insert("INSERT INTO buildings(name,code,address,status) VALUES(?,?,?,'ACTIVE')", code, code, "Regression test");
        long foreignBuilding = insert("INSERT INTO buildings(name,code,address,status) VALUES(?,?,?,'ACTIVE')", code + "B", code + "B", "Regression test");
        long household = household(building, code, "Chủ hộ cũ");
        long otherHousehold = household(building, code + "H", "Chủ hộ khác");
        long foreignHousehold = household(foreignBuilding, code + "B", "Chủ hộ tòa khác");
        long head = resident(building, household, "Chủ hộ cũ", "Chủ hộ");
        long member = resident(building, household, "Nguyễn Văn An", "Con");
        long otherHead = resident(building, otherHousehold, "Chủ hộ khác", "Chủ hộ");
        long foreignHead = resident(foreignBuilding, foreignHousehold, "Chủ hộ tòa khác", "Chủ hộ");
        long ended = insert("INSERT INTO household_members(building_id,resident_id,household_id,relation_to_owner,start_date,end_date) VALUES(?,?,?,'Chủ hộ','2023-01-01','2023-12-31')", building, head, household);
        long campaign = campaign(building, code);
        long foreignCampaign = campaign(foreignBuilding, code + "B");
        long record = debt(building, household, campaign);
        long otherRecord = debt(building, otherHousehold, campaign);
        long foreignRecord = debt(foreignBuilding, foreignHousehold, foreignCampaign);
        String username = code.toLowerCase(java.util.Locale.ROOT);
        insert("INSERT INTO users(full_name,username,email,password_hash,role,building_id,status) VALUES(?,?,?,'not-a-login-password','BUILDING_MANAGER',?,'ACTIVE')", "Regression manager", username, username + "@example.invalid", building);
        var principal = new TenantUserDetails(username, "", building, true, List.of());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, "", principal.getAuthorities()));
        return new Fixture(building, foreignBuilding, household, otherHousehold, foreignHousehold, head, member,
                otherHead, foreignHead, ended, campaign, foreignCampaign, record, otherRecord, foreignRecord, username, code, code);
    }
    private void rolledBack(Consumer<Fixture> check) {
        transaction.executeWithoutResult(status -> {
            try { check.accept(fixture()); }
            finally { status.setRollbackOnly(); }
        });
    }
    private String role(long resident) {
        return jdbc.queryForObject("SELECT relation_to_owner FROM residents WHERE id=?", String.class, resident);
    }
    private String membershipRole(long resident) {
        return jdbc.queryForObject("SELECT relation_to_owner FROM household_members WHERE resident_id=? AND end_date IS NULL", String.class, resident);
    }

    @Test void ownerChangeSynchronizesCurrentRolesAndLeavesEndedOtherHouseholdAndOtherTenantRowsUntouched() {
        rolledBack(f -> {
            Map<String,Object> ended = jdbc.queryForMap("SELECT * FROM household_members WHERE id=?", f.endedMembership());
            housing.changeOwner(f.household(), f.member());
            assertEquals("Nguyễn Văn An", jdbc.queryForObject("SELECT owner_name FROM households WHERE id=?", String.class, f.household()));
            assertEquals("Chủ hộ", role(f.member()));
            assertEquals("Khác", role(f.head()));
            assertEquals("Chủ hộ", membershipRole(f.member()));
            assertEquals("Khác", membershipRole(f.head()));
            assertEquals(ended, jdbc.queryForMap("SELECT * FROM household_members WHERE id=?", f.endedMembership()));
            assertEquals("Chủ hộ", role(f.otherHead()));
            assertEquals("Chủ hộ", membershipRole(f.otherHead()));
            assertEquals("Chủ hộ", role(f.foreignHead()));
            assertEquals("Chủ hộ", membershipRole(f.foreignHead()));
            assertThrows(BusinessException.class, () -> housing.changeOwner(f.household(), f.otherHead()));
            assertThrows(EmptyResultDataAccessException.class, () -> housing.changeOwner(f.foreignHousehold(), f.foreignHead()));
        });
    }

    @Test void memberAndManualPaymentsSettleTheHouseholdWhilePayerSnapshotsSurviveRenamesAndHeadChanges() {
        rolledBack(f -> {
            Map<String,Object> first = payments.pay(f.record(), Map.of("householdId", f.household(), "amount", "40.00",
                    "paymentMethod", "BANK_TRANSFER", "payerResidentId", f.member(), "payerName", "Chủ hộ cũ"), f.username());
            assertEquals(new BigDecimal("60.00"), first.get("amountRemaining"));
            jdbc.update("UPDATE residents SET full_name=? WHERE id=?", "Nguyễn Văn An mới", f.member());
            housing.changeOwner(f.household(), f.member());
            Map<String,Object> second = payments.pay(f.record(), Map.of("amount", "60.00", "payerName", "  Lê Thị Mai  "), f.username());
            assertEquals(0, ((BigDecimal) second.get("amountRemaining")).compareTo(BigDecimal.ZERO));
            assertEquals("PAID", fees.record(f.record()).get("status"));
            List<Map<String,Object>> history = fees.recordPayments(f.record());
            assertEquals(2, history.size());
            assertEquals("Lê Thị Mai", history.get(0).get("payerName"));
            assertEquals("Nguyễn Văn An", history.get(1).get("payerName"));
            assertEquals("Nguyễn Văn An mới", history.get(1).get("ownerName"));
            List<Map<String,Object>> exported = reports.exportPaymentRows(List.of(f.campaign()), 12, 2026);
            assertEquals(2, exported.size());
            assertEquals("Nguyễn Văn An", exported.get(1).get("payerName"));
            assertEquals(new BigDecimal("100.00"), fees.paymentTotals(null, null, null, "ALL", f.campaign(), null, null).get("totalAmount"));
        });
    }

    @Test void filtersTotalsAndBothExportQueriesStayCompleteBeyondTheHistoryDisplayLimit() {
        rolledBack(f -> {
            String payer = "Payer " + f.code();
            List<Object[]> batch = new ArrayList<>();
            for (int i = 0; i < 1005; i++) batch.add(new Object[]{f.building(), f.record(), i % 2 == 0 ? "CASH" : "BANK_TRANSFER", payer});
            jdbc.batchUpdate("INSERT INTO payments(building_id,fee_record_id,amount,payment_date,payment_method,payer_name) VALUES(?,?,1,'2026-12-01 23:59:59',?,?)", batch);
            jdbc.update("INSERT INTO payments(building_id,fee_record_id,amount,payment_date,payer_name) VALUES(?,?,99,'2026-12-02 00:00:00',?)", f.building(), f.record(), payer);
            jdbc.update("INSERT INTO payments(building_id,fee_record_id,amount,payment_date,payer_name) VALUES(?,?,500,'2026-12-01 12:00:00',?)", f.otherBuilding(), f.foreignRecord(), payer);

            List<Map<String,Object>> history = fees.paymentHistory(payer, "2026-12-01", "2026-12-01", "ALL", null, null, null);
            List<Map<String,Object>> exported = fees.exportPayments(payer, "2026-12-01", "2026-12-01", "ALL", null, null, null);
            Map<String,Object> totals = fees.paymentTotals(payer, "2026-12-01", "2026-12-01", "ALL", null, null, null);
            assertEquals(1000, history.size());
            assertEquals(1005, exported.size());
            assertEquals(exported.subList(0, 1000), history);
            assertEquals(1005L, ((Number) totals.get("transactionCount")).longValue());
            assertEquals(new BigDecimal("1005.00"), totals.get("totalAmount"));
            assertEquals(503L, ((Number) totals.get("cashCount")).longValue());
            assertEquals(502L, ((Number) totals.get("bankTransferCount")).longValue());
            assertEquals(502, fees.exportPayments(payer, "2026-12-01", "2026-12-01", "BANK_TRANSFER", f.campaign(), f.household(), f.apartment()).size());
            assertTrue(fees.exportPayments(payer, "2026-12-01", "2026-12-01", "ALL", f.campaign(), f.otherHousehold(), null).isEmpty());
            assertEquals(1006, reports.exportPaymentRows(List.of(f.campaign()), 12, 2026).size());
            assertTrue(reports.exportPaymentRows(List.of(f.foreignCampaign()), 12, 2026).isEmpty());
        });
    }

    @Test void refusesOtherHouseholdPayersAndForeignTenantRecordsWithoutWritingPayments() {
        rolledBack(f -> {
            assertEquals(f.head(), ((Number) fees.paymentMembers(f.record()).getFirst().get("id")).longValue());
            assertTrue(fees.paymentMembers(f.foreignRecord()).isEmpty());
            assertThrows(EmptyResultDataAccessException.class, () -> fees.paymentMember(f.foreignHead(), f.foreignHousehold()));
            assertThrows(BusinessException.class, () -> payments.pay(f.record(), Map.of("amount", 1, "payerResidentId", f.otherHead()), f.username()));
            assertThrows(BusinessException.class, () -> payments.pay(f.record(), Map.of("amount", 1, "payerResidentId", f.foreignHead()), f.username()));
            assertThrows(EmptyResultDataAccessException.class, () -> payments.pay(f.foreignRecord(), Map.of("amount", 1, "payerName", "An"), f.username()));
            assertTrue(fees.recordPayments(f.record()).isEmpty());
            assertEquals("UNPAID", fees.record(f.record()).get("status"));
        });
    }
}