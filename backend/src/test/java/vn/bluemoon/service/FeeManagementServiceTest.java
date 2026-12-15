package vn.bluemoon.service;

import org.junit.jupiter.api.Test;
import org.springframework.dao.EmptyResultDataAccessException;
import vn.bluemoon.exception.BusinessException;
import vn.bluemoon.repository.FeeManagementRepository;
import java.math.BigDecimal;
import java.util.Map;
import java.util.List;
import java.util.Collections;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FeeManagementServiceTest {
    private final FeeManagementRepository repo = mock(FeeManagementRepository.class);
    private final FeeManagementService service = new FeeManagementService(repo);

    @Test void manualReceivableRequiresExactPositiveIds() {
        for(String id:List.of("", "1.1", "0", "-1", "9223372036854775808")) {
            assertThrows(BusinessException.class,()->service.createManualReceivable(Map.of("campaignId",id,"householdId",1,"amountDue",300)));
            assertThrows(BusinessException.class,()->service.createManualReceivable(Map.of("campaignId",1,"householdId",id,"amountDue",300)));
        }
        verifyNoInteractions(repo);
    }

    @Test void calculatesTheAmountFromTheTariffNotAClientTotal() {
        when(repo.campaign(1)).thenReturn(Map.of("category","MANDATORY","status","OPEN","unit","m2","unitPrice",new BigDecimal("7000.00")));
        service.createManualReceivable(Map.of("campaignId",1,"householdId",2,"quantity","75.50","amountDue",1,"unitPrice",1));
        verify(repo).insertManualRecord(1,2,new BigDecimal("528500.00"));
        assertThrows(BusinessException.class,()->service.createManualReceivable(Map.of("campaignId",1,"householdId",2,"amountDue",300)));
        when(repo.campaign(1)).thenReturn(Map.of("category","MANDATORY","status","OPEN","unit","m2","unitPrice",new BigDecimal("2.01")));
        service.createManualReceivable(Map.of("campaignId",1,"householdId",3,"quantity","0.50"));
        verify(repo).insertManualRecord(1,3,new BigDecimal("1.01"));
    }

    @Test void rejectsInvalidAndFractionalVehicleCounts() {
        when(repo.campaign(1)).thenReturn(Map.of("category","MANDATORY","status","OPEN","unit","xe_may","unitPrice",70000));
        for(String quantity:List.of("0","-1","0.1","1.234","abc","99999999")) {
            assertThrows(BusinessException.class,()->service.createManualReceivable(Map.of("campaignId",1,"householdId",2,"quantity",quantity)));
        }
        verify(repo,never()).insertManualRecord(anyLong(),anyLong(),any());
    }

    @Test void recordsAuthenticatedCreator() {
        when(repo.record(1)).thenReturn(Map.of("campaignStatus","OPEN","status","UNPAID","amount_due",new BigDecimal("100"),"amount_paid",BigDecimal.ZERO));
        when(repo.actor("admin")).thenReturn(7L);
        service.pay(1,Map.of("amount",100,"payerName"," Lê Thị Mai "),"admin");
        verify(repo).addPayment(1,new BigDecimal("100"),"CASH","Lê Thị Mai","",7L);
        verify(repo).updateRecord(1,new BigDecimal("100"),"PAID");
    }

    @Test void generatesAreaHouseholdAndVehicleDebts() {
        for(String unit : new String[]{"m2","ho","xe"}) {
            reset(repo);
            when(repo.insertCampaign(anyString(),anyLong(),anyInt(),anyInt(),any())).thenReturn(1L);
            when(repo.feeType(2)).thenReturn(Map.of("category","MANDATORY","unit",unit,"unit_price",new BigDecimal("10")));
            when(repo.activeHouseholds(1)).thenReturn(java.util.List.of(Map.of("id",3L,"area",new BigDecimal("75.50"),"vehicleCount",2)));
            service.saveCampaign(null,Map.of("campaignName","Test","feeTypeId",2,"billingMonth",1,"billingYear",2026,"dueDate","2026-01-31"));
            verify(repo).insertManualRecord(1,3,new BigDecimal(unit.equals("m2")?"755.00":unit.equals("xe")?"20.00":"10.00"));
        }
    }

    @Test void rejectsNegativePrice() {
        assertThrows(BusinessException.class, () -> service.saveType(null, Map.of(
                "feeCode", "TEST", "feeName", "Test", "category", "MANDATORY",
                "unitPrice", -1, "unit", "ho")));
        verifyNoInteractions(repo);
    }

    @Test void rejectsOverpaymentWithoutWriting() {
        when(repo.record(1)).thenReturn(Map.of("campaignStatus","OPEN","status","PARTIAL","amount_due", new BigDecimal("100"),
                "amount_paid", new BigDecimal("80")));
        assertThrows(BusinessException.class, () -> service.pay(1, Map.of("amount", 30),"admin"));
        verify(repo).record(1);
        verifyNoMoreInteractions(repo);
    }

    @Test void rejectsClosingClosedCampaign() {
        when(repo.campaign(1)).thenReturn(Map.of("status", "CLOSED"));
        assertThrows(BusinessException.class, () -> service.close(1));
        verify(repo, never()).closeCampaign(anyLong());
    }

    private Map<String,Object> debt(String paid) {
        return Map.of("household_id",10L,"campaignStatus","OPEN","status","PARTIAL",
                "amount_due",new BigDecimal("100"),"amount_paid",new BigDecimal(paid));
    }

    @Test void memberPaysHouseholdDebtUsingTheAuthoritativeNameNotClientOwnerName() {
        when(repo.record(1)).thenReturn(debt("20"));
        when(repo.paymentMember(2L,10L)).thenReturn(Map.of("full_name","Nguyễn Văn An"));
        when(repo.actor("manager")).thenReturn(7L);
        when(repo.addPayment(1,new BigDecimal("30"),"BANK_TRANSFER","Nguyễn Văn An","Nộp thay",7L)).thenReturn(50L);
        when(repo.payment(50L)).thenReturn(Map.of("payerName","Nguyễn Văn An"));

        Map<String,Object> result=service.pay(1,Map.of("householdId",10L,"amount",30,"paymentMethod","BANK_TRANSFER",
                "payerResidentId","2","payerName","Tên chủ hộ giả","note","Nộp thay"),"manager");

        verify(repo).paymentMember(2L,10L);
        verify(repo).addPayment(1,new BigDecimal("30"),"BANK_TRANSFER","Nguyễn Văn An","Nộp thay",7L);
        verify(repo).updateRecord(1,new BigDecimal("50"),"PARTIAL");
        assertEquals(new BigDecimal("20"),result.get("amountPaidBefore"));
        assertEquals(new BigDecimal("30"),result.get("paymentAmount"));
        assertEquals(new BigDecimal("50"),result.get("amountPaidAfter"));
        assertEquals(new BigDecimal("50"),result.get("amountRemaining"));
        assertEquals(Map.of("payerName","Nguyễn Văn An"),result.get("payment"));
    }

    @Test void anotherMemberCanSettleTheRemainingHouseholdBalance() {
        when(repo.record(1)).thenReturn(debt("20"));
        when(repo.paymentMember(3L,10L)).thenReturn(Map.of("full_name","Trần Thị Bình"));
        when(repo.actor("admin")).thenReturn(7L);
        Map<String,Object> result=service.pay(1,Map.of("amount",80,"payerResidentId",3L),"admin");
        verify(repo).updateRecord(1,new BigDecimal("100"),"PAID");
        assertEquals(BigDecimal.ZERO,result.get("amountRemaining"));
    }

    @Test void rejectsPayerFromAnotherHouseholdBeforeWriting() {
        when(repo.record(1)).thenReturn(debt("20"));
        when(repo.paymentMember(999L,10L)).thenThrow(new EmptyResultDataAccessException(1));
        assertThrows(BusinessException.class,()->service.pay(1,Map.of("amount",10,"payerResidentId",999L),"admin"));
        verify(repo,never()).addPayment(anyLong(),any(),anyString(),anyString(),anyString(),anyLong());
        verify(repo,never()).updateRecord(anyLong(),any(),anyString());
        verify(repo,never()).actor(anyString());
    }

    @Test void rejectsMalformedResidentIdsWithoutFallingBackToTheOwner() {
        when(repo.record(1)).thenReturn(debt("20"));
        for(String residentId:new String[]{"0","-1","1.5","not-an-id","9223372036854775808"}) {
            assertThrows(BusinessException.class,()->service.pay(1,Map.of("amount",10,"payerResidentId",residentId,"payerName","Chủ hộ"),"admin"));
        }
        verify(repo,never()).paymentMember(anyLong(),anyLong());
        verify(repo,never()).updateRecord(anyLong(),any(),anyString());
    }

    @Test void requiresAnActualPayerForNewPaymentsButDoesNotRewriteHistory() {
        when(repo.record(1)).thenReturn(debt("20"));
        assertThrows(BusinessException.class,()->service.pay(1,Map.of("amount",10),"admin"));
        assertThrows(BusinessException.class,()->service.pay(1,Map.of("amount",10,"payerName","   "),"admin"));
        assertThrows(BusinessException.class,()->service.pay(1,Map.of("amount",10,"payerName","A".repeat(101)),"admin"));
        assertThrows(BusinessException.class,()->service.pay(1,Map.of("amount",10,"payerName","An","note","A".repeat(256)),"admin"));
        verify(repo,never()).updateRecord(anyLong(),any(),anyString());
    }

    @Test void rejectsAPaymentCreditedToAnotherHousehold() {
        when(repo.record(1)).thenReturn(debt("20"));
        assertThrows(BusinessException.class,()->service.pay(1,Map.of("amount",10,"householdId",20L,"payerName","An"),"admin"));
        verify(repo).record(1);
        verifyNoMoreInteractions(repo);
    }

    @Test void validatesDatesBeforeExporting() {
        assertThrows(BusinessException.class,()->service.exportPayments(null,"2026-12-02","2026-12-01","ALL",null,null,null));
        assertThrows(BusinessException.class,()->service.exportPayments(null,"not-a-date",null,"ALL",null,null,null));
        verifyNoInteractions(repo);
    }

    @Test void historyUsesUncappedAggregatesRatherThanSummingTheFirstThousandRows() {
        List<Map<String,Object>> rows=Collections.nCopies(1000,Map.of("paymentAmount",new BigDecimal("10")));
        Map<String,Object> totals=Map.of("transactionCount",1001L,"totalAmount",new BigDecimal("10010"));
        when(repo.paymentHistory("An","2026-12-01","2026-12-12","CASH",3L,10L,"A101")).thenReturn(rows);
        when(repo.paymentTotals("An","2026-12-01","2026-12-12","CASH",3L,10L,"A101")).thenReturn(totals);

        Map<String,Object> result=service.paymentHistory("An","2026-12-01","2026-12-12","CASH",3L,10L,"A101");

        assertSame(rows,result.get("items"));
        assertSame(totals,result.get("summary"));
        assertEquals(1000,result.get("limit"));
        verify(repo).paymentHistory("An","2026-12-01","2026-12-12","CASH",3L,10L,"A101");
        verify(repo).paymentTotals("An","2026-12-01","2026-12-12","CASH",3L,10L,"A101");
    }

    @Test void rejectsNonpositiveAndOverprecisionAmountsAndInvalidMethodsBeforeWriting() {
        when(repo.record(1)).thenReturn(debt("20"));
        for(String amount:new String[]{"0","-1","0.001","invalid"}) {
            assertThrows(BusinessException.class,()->service.pay(1,Map.of("amount",amount,"payerName","An"),"admin"));
        }
        assertThrows(BusinessException.class,()->service.pay(1,Map.of("amount",1,"paymentMethod","CARD","payerName","An"),"admin"));
        verify(repo,never()).updateRecord(anyLong(),any(),anyString());
        verify(repo,never()).actor(anyString());
    }
}