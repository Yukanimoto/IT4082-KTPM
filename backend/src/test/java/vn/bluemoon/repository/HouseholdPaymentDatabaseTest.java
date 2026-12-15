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

    @Test void createsBothFeeTypesAndRecordsDonationsAndInvoicesSeparately() {
        rolledBack(f -> {
            var fund=payments.saveType(null,Map.of("feeCode",f.code()+"V","feeName","Quỹ từ thiện","category","VOLUNTARY"));
            Object fundId=fund.get("id");
            assertEquals("tuy_tam",fund.get("unit"));
            assertEquals(1,payments.voluntaryContributionTotals().size());
            assertThrows(BusinessException.class,()->payments.addVoluntaryContribution(Map.of("feeTypeId",fundId,"householdId",f.foreignHousehold(),"residentId",f.foreignHead(),"amount",100)));
            payments.addVoluntaryContribution(Map.of("feeTypeId",fundId,"householdId",f.household(),"amount",50000,"residentId",f.head(),"note","Đóng góp"));
            assertEquals("Chủ hộ cũ",payments.voluntaryContributions().getFirst().get("residentName"));
            assertEquals("Quỹ từ thiện",payments.voluntaryContributions().getFirst().get("feeName"));
            assertEquals(new BigDecimal("50000.00"),payments.voluntaryContributionTotals().getFirst().get("totalAmount"));
            assertEquals(new BigDecimal("50000.00"),reports.getVoluntaryContributionStats().get("totalAmount"));
            assertEquals(2,payments.receivables("","ALL").size());
            long legacy=insert("INSERT INTO fee_campaigns(building_id,campaign_name,fee_type_id,billing_month,billing_year,due_date) VALUES(?,?,?,10,2026,'2026-10-31')",f.building(),f.code(),fundId);
            long oldRecord=debt(f.building(),f.household(),legacy);
            insert("INSERT INTO payments(building_id,fee_record_id,amount,payer_name) VALUES(?,?,40,'An')",f.building(),oldRecord);
            assertEquals(2,payments.voluntaryContributions().size());
            assertEquals(new BigDecimal("50040.00"),payments.voluntaryContributionTotals().getFirst().get("totalAmount"));
            assertEquals(new BigDecimal("50040.00"),reports.getVoluntaryContributionStats().get("totalAmount"));
            assertEquals(new BigDecimal("200.00"),reports.getOverallFeeStats().get("totalAmountDue"));
            assertEquals(2,payments.receivables("","ALL").size());

            var type=payments.saveType(null,Map.of("feeCode",f.code()+"D","feeName","Điện","category","MANDATORY","unit","hoa_don"));
            assertEquals("MONTH",type.get("billing_period"));
            var campaign=payments.saveCampaign(null,Map.of("feeTypeId",type.get("id"),"billingMonth",12,"billingYear",2026,"dueDate","2026-12-31"));
            long id=((Number)campaign.get("id")).longValue();
            assertEquals(0,fees.recordCount(id));
            Map<String,Object> request=Map.of("campaignId",String.valueOf(id),"householdId",String.valueOf(f.household()),"amountDue","180000");
            payments.createManualReceivable(request);
            assertThrows(BusinessException.class,()->payments.createManualReceivable(request));
            long record=jdbc.queryForObject("SELECT id FROM fee_records WHERE campaign_id=?",Long.class,id);
            payments.close(id);
            payments.pay(record,Map.of("payerName","An","amount",80000),f.username());
            assertEquals("PARTIAL",fees.record(record).get("status"));
            payments.pay(record,Map.of("payerName","An","amount",100000),f.username());
            assertEquals("PAID",fees.record(record).get("status"));
        });
    }

    @Test void newHouseholdOwnerIsListedAsResidentMemberAndContributorWithoutExtraPersonalDetails() {
        rolledBack(f -> {
            long apartment=insert("INSERT INTO apartments(building_id,apartment_code,floor,area,status) VALUES(?,?,1,75,'VACANT')",f.building(),f.code()+"A");
            var household=housing.save("households",null,Map.of("household_code",f.code()+"N","apartment_id",apartment,
                    "owner_name","Chủ hộ mới","move_in_date","2026-01-01","status","ACTIVE"));
            long id=((Number)household.get("id")).longValue();
            var people=housing.list("residents").stream().filter(row->((Number)row.get("household_id")).longValue()==id).toList();
            assertEquals(1,people.size());
            var head=people.getFirst();
            assertEquals("Chủ hộ mới",head.get("full_name"));
            assertNull(head.get("date_of_birth"));
            assertNull(head.get("gender"));
            long resident=((Number)head.get("id")).longValue();
            assertEquals("Chủ hộ",membershipRole(resident));
            var members=payments.contributionMembers(id);
            assertEquals(1,members.size());
            assertEquals(head.get("id"),members.getFirst().get("id"));
            assertEquals("Chủ hộ",members.getFirst().get("relationToOwner"));
            var fund=payments.saveType(null,Map.of("feeCode",f.code()+"V","feeName","Quỹ","category","VOLUNTARY"));
            payments.addVoluntaryContribution(Map.of("feeTypeId",fund.get("id"),"householdId",id,"residentId",String.valueOf(resident),"amount",100));
            assertEquals("Chủ hộ mới",payments.voluntaryContributions().getFirst().get("residentName"));
        });
    }

    @Test void contributionRequiresAnActualPayerAndKeepsTheirName() {
        rolledBack(f -> {
            var fund=payments.saveType(null,Map.of("feeCode",f.code()+"V","feeName","Quỹ","category","VOLUNTARY"));
            Object id=fund.get("id");
            assertEquals(2,payments.contributionMembers(f.household()).size());
            assertTrue(payments.contributionMembers(f.foreignHousehold()).isEmpty());
            assertThrows(BusinessException.class,()->payments.addVoluntaryContribution(Map.of("feeTypeId",id,"householdId",f.household(),"residentId",f.otherHead(),"amount",100)));
            assertThrows(BusinessException.class,()->payments.addVoluntaryContribution(Map.of("feeTypeId",id,"householdId",f.household(),"amount",100)));
            for(String name:List.of("  ","Người nhập tay","A".repeat(101))) {
                assertThrows(BusinessException.class,()->payments.addVoluntaryContribution(Map.of("feeTypeId",id,"householdId",f.household(),"payerName",name,"amount",100)));
            }
            payments.addVoluntaryContribution(Map.of("feeTypeId",id,"householdId",f.household(),"residentId",f.member(),"payerName","Tên khác","amount",100));
            jdbc.update("UPDATE residents SET full_name='Changed' WHERE id=?",f.member());
            assertEquals(1,payments.voluntaryContributions().size());
            assertEquals("Nguyễn Văn An",payments.voluntaryContributions().getFirst().get("residentName"));
        });
    }

    @Test void manualQuantityUsesTheCampaignTariffAndExcludesAlreadyBilledHouseholds() {
        rolledBack(f -> {
            var type=payments.saveType(null,Map.of("feeCode",f.code()+"P","feeName","Xe máy","category","MANDATORY","unit","xe_may","unitPrice",70000));
            long typeId=((Number)type.get("id")).longValue();
            var campaign=payments.saveCampaign(null,Map.of("feeTypeId",typeId,"billingMonth",11,"billingYear",2026,"dueDate","2026-11-30","autoGenerate",false));
            long id=((Number)campaign.get("id")).longValue();
            assertEquals(0,fees.recordCount(id));
            assertEquals(2,payments.activeHouseholdChoices(id).size());
            payments.saveType(typeId,Map.of("feeCode",f.code()+"P","feeName","Xe máy","category","MANDATORY","unit","m2","unitPrice",9000));
            var choice=payments.mandatoryCampaigns().stream().filter(c->((Number)c.get("id")).longValue()==id).findFirst().orElseThrow();
            assertEquals("xe_may",choice.get("unit"));
            assertEquals(new BigDecimal("70000.00"),choice.get("unitPrice"));
            payments.createManualReceivable(Map.of("campaignId",id,"householdId",f.household(),"quantity","2"));
            assertEquals(new BigDecimal("140000.00"),jdbc.queryForObject("SELECT amount_due FROM fee_records WHERE campaign_id=?",BigDecimal.class,id));
            assertEquals(1,payments.activeHouseholdChoices(id).size());
            assertEquals(f.otherHousehold(),((Number)payments.activeHouseholdChoices(id).getFirst().get("id")).longValue());
        });
    }

    @Test void editedAreaRateAppliesToNewCampaignsOnly() {
        rolledBack(f -> {
            var type=payments.saveType(null,Map.of("feeCode",f.code()+"M","feeName","Dịch vụ","category","MANDATORY","unit","m2","unitPrice","2500"));
            long id=((Number)type.get("id")).longValue();
            var first=payments.saveCampaign(null,Map.of("feeTypeId",id,"billingMonth",10,"billingYear",2026,"dueDate","2026-10-31"));
            payments.saveType(id,Map.of("feeCode",f.code()+"M","feeName","Dịch vụ","category","MANDATORY","unit","m2","unitPrice","7000"));
            var next=payments.saveCampaign(null,Map.of("feeTypeId",id,"billingMonth",11,"billingYear",2026,"dueDate","2026-11-30"));
            String due="SELECT amount_due FROM fee_records WHERE campaign_id=? AND household_id=?";
            assertEquals(new BigDecimal("187500.00"),jdbc.queryForObject(due,BigDecimal.class,first.get("id"),f.household()));
            assertEquals(new BigDecimal("525000.00"),jdbc.queryForObject(due,BigDecimal.class,next.get("id"),f.household()));
        });
    }

    @Test void chargesOnlyActiveVehiclesOfTheChosenKind() {
        rolledBack(f -> {
            for(String kind:List.of("XE_MAY","O_TO","XE_DAP"))
                insert("INSERT INTO vehicles(building_id,household_id,plate_number,vehicle_type,registered_date) VALUES(?,?,?,?,'2026-01-01')",f.building(),f.household(),f.code()+kind,kind);
            for(String unit:List.of("xe_may","o_to")) {
                int price=unit.equals("xe_may")?70000:1200000;
                var type=payments.saveType(null,Map.of("feeCode",f.code()+unit,"feeName",unit,"category","MANDATORY","unit",unit,"unitPrice",price));
                var campaign=payments.saveCampaign(null,Map.of("feeTypeId",type.get("id"),"billingMonth",11,"billingYear",2026,"dueDate","2026-11-30"));
                assertEquals(BigDecimal.valueOf(price).setScale(2),jdbc.queryForObject("SELECT amount_due FROM fee_records WHERE campaign_id=?",BigDecimal.class,campaign.get("id")));
            }
        });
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