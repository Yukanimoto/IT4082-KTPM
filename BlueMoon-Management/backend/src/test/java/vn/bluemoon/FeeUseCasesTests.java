package vn.bluemoon;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.bluemoon.service.*;
import vn.bluemoon.exception.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={
    "spring.datasource.url=jdbc:h2:mem:fee_test;MODE=MySQL;DATABASE_TO_UPPER=FALSE;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.datasource.driver-class-name=org.h2.Driver", "spring.jpa.hibernate.ddl-auto=none",
    "spring.sql.init.mode=never", "spring.jpa.show-sql=false"
})
class FeeUseCasesTests {
    @Autowired JdbcTemplate jdbc;
    @Autowired PaymentService payments;
    @Autowired FeeService fees;
    @Autowired ReportService reports;
    @BeforeEach void setup() {
        jdbc.execute("DROP ALL OBJECTS");
        jdbc.execute("CREATE TABLE users(id BIGINT PRIMARY KEY,username VARCHAR(50),full_name VARCHAR(100),is_active BOOLEAN)");
        jdbc.execute("CREATE TABLE apartments(id BIGINT PRIMARY KEY,apartment_code VARCHAR(20),floor INT,area DECIMAL(6,2),room_type VARCHAR(20),status VARCHAR(20))");
        jdbc.execute("CREATE TABLE households(id BIGINT PRIMARY KEY,household_code VARCHAR(20),apartment_id BIGINT,owner_name VARCHAR(100),phone VARCHAR(15),move_in_date DATE,status VARCHAR(20))");
        jdbc.execute("CREATE TABLE residents(id BIGINT PRIMARY KEY,household_id BIGINT,full_name VARCHAR(100),date_of_birth DATE,gender VARCHAR(10),cccd VARCHAR(20),relation_to_owner VARCHAR(50),residence_status VARCHAR(20),phone VARCHAR(15))");
        jdbc.execute("CREATE TABLE vehicles(id BIGINT PRIMARY KEY,household_id BIGINT,status VARCHAR(20))");
        jdbc.execute("CREATE TABLE fee_types(id BIGINT PRIMARY KEY,fee_code VARCHAR(30),fee_name VARCHAR(100),category VARCHAR(20))");
        jdbc.execute("CREATE TABLE fee_campaigns(id BIGINT PRIMARY KEY,campaign_name VARCHAR(150),fee_type_id BIGINT,billing_month INT,billing_year INT,due_date DATE,status VARCHAR(20),created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        jdbc.execute("CREATE TABLE fee_records(id BIGINT PRIMARY KEY,household_id BIGINT,campaign_id BIGINT,amount_due DECIMAL(12,2),amount_paid DECIMAL(12,2),status VARCHAR(20))");
        jdbc.execute("CREATE TABLE payments(id BIGINT AUTO_INCREMENT PRIMARY KEY,fee_record_id BIGINT,amount DECIMAL(12,2),payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,payment_method VARCHAR(30),payer_name VARCHAR(100),note VARCHAR(255),created_by BIGINT)");
        jdbc.update("INSERT INTO users VALUES(1,'admin','Ban quản trị',TRUE)");
        jdbc.update("INSERT INTO apartments VALUES(1,'A101',1,75,'2PN','OCCUPIED')");
        jdbc.update("INSERT INTO households VALUES(1,'HG001',1,'Nguyễn Văn A','0901234567','2026-01-01','ACTIVE')");
        jdbc.update("INSERT INTO fee_types VALUES(1,'DV','Phí dịch vụ','MANDATORY'),(2,'TN','Quỹ tự nguyện','VOLUNTARY')");
        jdbc.update("INSERT INTO fee_campaigns(id,campaign_name,fee_type_id,billing_month,billing_year,due_date,status) VALUES(1,'Dịch vụ tháng 11',1,11,2026,?,'OPEN'),(2,'Đóng góp tháng 11',2,11,2026,?,'OPEN')",FeeService.today().minusDays(1),FeeService.today().minusDays(1));
        jdbc.update("INSERT INTO fee_records VALUES(1,1,1,100,0,'UNPAID'),(2,1,2,500,0,'UNPAID')");
    }
    PaymentService.PaymentRequest payment(long record,String amount) {
        return new PaymentService.PaymentRequest(record,new BigDecimal(amount),FeeService.today(),"CASH","Nguyễn Văn A",null);
    }
    BigDecimal paid() { return jdbc.queryForObject("SELECT amount_paid FROM fee_records WHERE id=1",BigDecimal.class); }
    int count() { return jdbc.queryForObject("SELECT COUNT(*) FROM payments",Integer.class); }

    @Test void partialThenFullPaymentPreservesHistory() {
        payments.record(payment(1,"30"),"admin");
        assertEquals(0,paid().compareTo(new BigDecimal("30")));
        assertEquals("PARTIAL",fees.detail(1).get("status"));
        payments.record(payment(1,"70"),"admin");
        assertEquals("PAID",fees.detail(1).get("status"));
        assertEquals(2,count());
        assertThrows(BusinessException.class,()->payments.record(payment(1,"1"),"admin"));
        assertEquals(2,count());
    }
    @Test void rejectsInvalidAmountsWithoutWriting() {
        for(String amount:List.of("0","-1","100.01","0.001","10000000000"))
            assertThrows(BusinessException.class,()->payments.record(payment(1,amount),"admin"));
        assertEquals(0,count()); assertEquals(0,paid().signum());
    }
    @Test void missingRecordAndMissingInputAreRejected() {
        assertThrows(ResourceNotFoundException.class,()->payments.record(payment(99,"10"),"admin"));
        assertThrows(BusinessException.class,()->payments.record(new PaymentService.PaymentRequest(null,null,null,null,null,null),"admin"));
    }
    @Test void futureDateAndUnsupportedMethodAreRejected() {
        assertThrows(BusinessException.class,()->payments.record(new PaymentService.PaymentRequest(1L,BigDecimal.ONE,FeeService.today().plusDays(1),"CASH",null,null),"admin"));
        assertThrows(BusinessException.class,()->payments.record(new PaymentService.PaymentRequest(1L,BigDecimal.ONE,FeeService.today(),"INVALID",null,null),"admin"));
        assertEquals(0,count());
    }
    @Test void transactionRollsBackInsertedPaymentWhenBalanceUpdateFails() {
        jdbc.execute("ALTER TABLE fee_records ADD CONSTRAINT reject_update CHECK(amount_paid<50)");
        assertThrows(RuntimeException.class,()->payments.record(payment(1,"70"),"admin"));
        assertEquals(0,count()); assertEquals(0,paid().signum());
    }
    @Test void concurrentCollectorsCannotOverpay() throws Exception {
        ExecutorService pool=Executors.newFixedThreadPool(2);
        CountDownLatch start=new CountDownLatch(1);
        Callable<Boolean> collect=()->{ start.await(); try {payments.record(payment(1,"80"),"admin");return true;} catch(BusinessException expected){return false;} };
        try {
            Future<Boolean> a=pool.submit(collect),b=pool.submit(collect); start.countDown();
            assertNotEquals(a.get(15,TimeUnit.SECONDS),b.get(15,TimeUnit.SECONDS));
            assertEquals(1,count()); assertEquals(0,paid().compareTo(new BigDecimal("80")));
        } finally { pool.shutdownNow(); }
    }
    @Test void voluntaryFundsNeverBecomeMandatoryDebtOrOverdue() {
        payments.record(payment(2,"200"),"admin");
        Map<?,?> summary=(Map<?,?>)fees.dashboard().get("summary");
        assertEquals(0,FeeService.money(summary.get("totalDue")).compareTo(new BigDecimal("100")));
        assertEquals(0,FeeService.money(summary.get("mandatoryRemaining")).compareTo(new BigDecimal("100")));
        assertEquals(0,FeeService.money(summary.get("voluntaryPaid")).compareTo(new BigDecimal("200")));
        assertEquals(false,fees.detail(2).get("overdue"));
        assertEquals(1,((List<?>)fees.list(Map.of("status","OVERDUE")).get("details")).size());
    }
    @Test void reportsDoNotMultiplyDueWhenOneBillHasMultiplePayments() {
        payments.record(payment(1,"30"),"admin"); payments.record(payment(1,"20"),"admin");
        Map<?,?> summary=(Map<?,?>)fees.list(Map.of()).get("summary");
        assertEquals(0,FeeService.money(summary.get("totalDue")).compareTo(new BigDecimal("100")));
        assertEquals(0,FeeService.money(summary.get("totalPaid")).compareTo(new BigDecimal("50")));
        assertEquals(50.0,summary.get("completionRate"));
    }
    @Test void historyIncludesEntireLastDayAndDoesNotMutateData() {
        jdbc.update("INSERT INTO payments(fee_record_id,amount,payment_date,payment_method,created_by) VALUES(1,10,'2026-11-30 23:59:59','CASH',1),(1,10,'2026-12-01 00:00:00','CASH',1)");
        var rows=payments.history(Map.of("fromDate","2026-11-01","toDate","2026-11-30","paymentMethod","CASH")).content();
        assertEquals(1,rows.size()); assertEquals(2,count());
        assertEquals(0,paid().signum());
    }
    @Test void rejectsInvalidFilterDatesAndEnums() {
        for(Map<String,String> p:List.of(Map.of("month","13"),Map.of("year","0"),Map.of("category","BAD"),Map.of("groupBy","BAD"),Map.of("householdId","-1"),Map.of("fromDate","2026-02-30"),Map.of("fromDate","2026-12-01","toDate","2026-11-01")))
            assertThrows(BusinessException.class,()->fees.list(p));
        assertThrows(BusinessException.class,()->payments.history(Map.of("fromDate","2026-12-01","toDate","2026-11-01")));
    }
    @Test void emptyDatasetAndZeroDenominatorAreHandled() {
        jdbc.update("DELETE FROM fee_records");
        Map<?,?> result=fees.list(Map.of());
        assertTrue(((List<?>)result.get("details")).isEmpty());
        assertEquals(0.0,((Map<?,?>)result.get("summary")).get("completionRate"));
    }
    @Test void billingPeriodFiltersKeepUnpaidBills() {
        assertEquals(2,((List<?>)fees.list(Map.of("fromDate","2026-11-10","toDate","2026-11-20")).get("details")).size());
        assertEquals(0,((List<?>)fees.list(Map.of("month","12")).get("details")).size());
        assertEquals(1,((List<?>)fees.list(Map.of("recordId","1")).get("details")).size());
    }
    @Test void searchValidatesTypeAndCanOpenDetails() {
        assertThrows(BusinessException.class,()->reports.searchAll("BAD","","ALL"));
        assertThrows(BusinessException.class,()->reports.searchAll("APARTMENT","","PAID"));
        assertNotNull(reports.detail("HOUSEHOLD",1));
        assertThrows(ResourceNotFoundException.class,()->reports.detail("HOUSEHOLD",99));
    }
    @Test void groupingAndTotalsUseSameFilteredRows() {
        payments.record(payment(1,"25"),"admin");
        for(String grouping:List.of("TIME","FEE","STATUS")) {
            Map<?,?> result=fees.list(Map.of("groupBy",grouping,"category","MANDATORY"));
            var groups=(List<?>)result.get("groups");
            assertEquals(1,groups.size()); assertEquals(1,((List<?>)result.get("details")).size());
            assertEquals(0,FeeService.money(((Map<?,?>)groups.get(0)).get("totalPaid")).compareTo(new BigDecimal("25")));
        }
    }
    @Test void zeroTargetVoluntaryContributionCanBeRecorded() {
        jdbc.update("UPDATE fee_records SET amount_due=0 WHERE id=2");
        payments.record(payment(2,"123"),"admin");
        assertEquals("PAID",fees.detail(2).get("status"));
        assertEquals(false,fees.detail(2).get("overdue"));
    }
    @Test void feeSearchSupportsHouseholdAndFeeCodes() {
        assertEquals(2,((List<?>)reports.searchAll("FEE","HG001","ALL").get("feeRecords")).size());
        assertEquals(1,((List<?>)reports.searchAll("FEE","DV","ALL").get("feeRecords")).size());
    }
    @Test void searchTreatsWildcardCharactersAsLiteralText() {
        for(String type:List.of("APARTMENT","HOUSEHOLD","RESIDENT","FEE")) {
            Map<?,?> result=reports.searchAll(type,"%","ALL");
            assertTrue(((List<?>)result.values().iterator().next()).isEmpty());
        }
    }
    @Test void equalFeeNamesDoNotMergeDifferentFeeTypes() {
        jdbc.update("UPDATE fee_types SET fee_name='Phí dịch vụ' WHERE id=2");
        List<?> groups=(List<?>)fees.list(Map.of("groupBy","FEE")).get("groups");
        assertEquals(2,groups.size());
        assertNotEquals(((Map<?,?>)groups.get(0)).get("key"),((Map<?,?>)groups.get(1)).get("key"));
    }
    @Test void dashboardShowsNewCampaignWithoutBills() {
        jdbc.update("INSERT INTO fee_campaigns(id,campaign_name,fee_type_id,billing_month,billing_year,due_date,status,created_at) VALUES(3,'Đợt mới chưa phân bổ',1,1,2025,'2025-01-31','OPEN','2099-01-01 00:00:00')");
        List<?> recent=(List<?>)fees.dashboard().get("recentCampaigns");
        assertNotNull(recent);
        assertEquals(3,((Number)((Map<?,?>)recent.get(0)).get("campaignId")).intValue());
    }
    @Test void openContributionNeverShowsNegativeRemainingInSearch() {
        jdbc.update("UPDATE fee_records SET amount_due=0 WHERE id=2");
        payments.record(payment(2,"123"),"admin");
        var row=(Map<?,?>)reports.detail("FEE",2);
        assertEquals(0,FeeService.money(row.get("amountRemaining")).signum());
    }
    @Test void paymentHistoryCanFilterByFeeType() {
        payments.record(payment(1,"10"),"admin"); payments.record(payment(2,"20"),"admin");
        var history=payments.history(Map.of("feeTypeId","1")).content();
        assertEquals(1,history.size());
        assertEquals(0,FeeService.money(history.get(0).get("amount")).compareTo(BigDecimal.TEN));
    }
    @Test void openContributionCannotOverflowStoredBalance() {
        jdbc.update("UPDATE fee_records SET amount_due=0,amount_paid=9999999999.99 WHERE id=2");
        assertThrows(BusinessException.class,()->payments.record(payment(2,"1"),"admin"));
        assertEquals(0,count());
    }
    @Test void statisticsRequiresDatesAndGroupingFromUseCase21() {
        for (Map<String,String> params : List.of(Map.<String,String>of(),
                Map.of("fromDate","2026-11-01","groupBy","FEE"),
                Map.of("toDate","2026-11-30","groupBy","FEE"),
                Map.of("fromDate","2026-11-01","toDate","2026-11-30")))
            assertThrows(BusinessException.class, () -> fees.statistics(params));
        Map<?,?> result = fees.statistics(Map.of("fromDate","2026-11-01","toDate","2026-11-30","groupBy","FEE"));
        assertEquals(2,((List<?>)result.get("details")).size());
        assertNotNull(fees.list(Map.of())); // Dashboard and tracking may still load all periods.
    }

    @Test void paginationKeepsFullTotalsAndDoesNotRepeatRows() {
        for(int i=3;i<=32;i++) {
            jdbc.update("INSERT INTO fee_campaigns(id,campaign_name,fee_type_id,billing_month,billing_year,due_date,status) VALUES(?,?,1,11,2026,'2026-11-30','OPEN')",i,"Đợt "+i);
            jdbc.update("INSERT INTO fee_records VALUES(?,1,?,100,0,'UNPAID')",i,i);
        }
        var first=fees.list(Map.of("size","25","page","0"));
        var next=fees.list(Map.of("size","25","page","1"));
        assertEquals(25,((List<?>)first.get("details")).size());
        assertEquals(7,((List<?>)next.get("details")).size());
        assertEquals(first.get("summary"),next.get("summary"));
        assertEquals(first.get("groups"),next.get("groups"));
        var summary=(Map<?,?>)first.get("summary");
        assertEquals(0,FeeService.money(summary.get("totalDue")).compareTo(new BigDecimal("3100")));
        assertEquals(32,((Number)summary.get("recordCount")).intValue());
        var ids=new HashSet<Object>();
        for(Object row:(List<?>)first.get("details"))assertTrue(ids.add(((Map<?,?>)row).get("id")));
        for(Object row:(List<?>)next.get("details"))assertTrue(ids.add(((Map<?,?>)row).get("id")));
        assertTrue(((List<?>)fees.list(Map.of("page","99")).get("details")).isEmpty());
    }

    @Test void rejectsUnboundedOrInvalidPagination() {
        for(Map<String,String> p:List.of(Map.of("page","-1"),Map.of("page","1000001"),
                Map.of("size","0"),Map.of("size","101"),Map.of("size","1.5"))) {
            assertThrows(BusinessException.class,()->fees.list(p));
            assertThrows(BusinessException.class,()->payments.history(p));
        }
    }

    @Test void paymentPagesAndBillDetailKeepTotalForAllTransactions() {
        for(int i=0;i<30;i++)payments.record(payment(1,"1"),"admin");
        PageResult first=payments.history(Map.of("size","25"));
        PageResult next=payments.history(Map.of("size","25","page","1"));
        assertEquals(25,first.content().size()); assertEquals(5,next.content().size());
        assertEquals(30,((Number)first.pagination().get("totalElements")).intValue());
        assertEquals(first.summary(),next.summary());
        assertEquals(0,FeeService.money(next.summary().get("totalAmount")).compareTo(new BigDecimal("30")));
        assertEquals(25,((List<?>)fees.detail(1).get("payments")).size());
        assertEquals(5,((List<?>)fees.detail(1,Map.of("page","1")).get("payments")).size());
        var dashboard=fees.dashboard();
        assertFalse(dashboard.containsKey("details"));
        assertEquals(5,((List<?>)dashboard.get("recentPayments")).size());
        assertEquals(30,((Number)((Map<?,?>)((List<?>)dashboard.get("recentPayments")).get(0)).get("id")).intValue());
    }

    @Test void statisticDrillDownFiltersBeforePaginationAndPreservesGlobalSummary() {
        for(String groupBy:List.of("FEE","TIME","STATUS")) {
            var all=fees.list(Map.of("groupBy",groupBy));
            for(Object entry:(List<?>)all.get("groups")) {
                var group=(Map<?,?>)entry;
                var selected=fees.list(Map.of("groupBy",groupBy,"groupKey",group.get("key").toString(),"size","1"));
                assertEquals(all.get("summary"),selected.get("summary"));
                assertEquals(((Number)group.get("recordCount")).longValue(),
                    ((Number)((Map<?,?>)selected.get("pagination")).get("totalElements")).longValue());
                assertEquals(1,((List<?>)selected.get("details")).size());
            }
        }
        var time=fees.list(Map.of("groupBy","TIME","groupKey","2026-11"));
        assertEquals(2,((List<?>)time.get("details")).size());
    }

    @Test void searchDetailFindsRecordBeyondTheFirstPage() {
        for(int i=1;i<=30;i++) jdbc.update("INSERT INTO residents VALUES(?,1,?,'1990-01-01','MALE',NULL,'Con','THUONG_TRU',NULL)",i,"Cư dân "+i);
        var first=reports.searchAll("RESIDENT","","ALL",new PageRequest(0,25));
        var next=reports.searchAll("RESIDENT","","ALL",new PageRequest(1,25));
        assertEquals(25,((List<?>)first.get("residents")).size());
        assertEquals(5,((List<?>)next.get("residents")).size());
        assertEquals(30,((Number)((Map<?,?>)first.get("pagination")).get("totalElements")).intValue());
        assertEquals(30,((Number)((Map<?,?>)reports.detail("RESIDENT",30)).get("id")).intValue());
        assertThrows(ResourceNotFoundException.class,()->reports.detail("RESIDENT",31));
    }
}
