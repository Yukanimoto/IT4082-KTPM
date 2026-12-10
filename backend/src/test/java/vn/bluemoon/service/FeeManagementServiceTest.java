package vn.bluemoon.service;

import org.junit.jupiter.api.Test;
import vn.bluemoon.exception.BusinessException;
import vn.bluemoon.repository.FeeManagementRepository;
import java.math.BigDecimal;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class FeeManagementServiceTest {
    private final FeeManagementRepository repo = mock(FeeManagementRepository.class);
    private final FeeManagementService service = new FeeManagementService(repo);

    @Test void recordsAuthenticatedCreator() {
        when(repo.record(1)).thenReturn(Map.of("campaignStatus","OPEN","status","UNPAID","amount_due",new BigDecimal("100"),"amount_paid",BigDecimal.ZERO));
        when(repo.actor("admin")).thenReturn(7L);
        service.pay(1,Map.of("amount",100),"admin");
        verify(repo).addPayment(1,new BigDecimal("100"),"CASH","","",7L);
        verify(repo).updateRecord(1,new BigDecimal("100"),"PAID");
    }

    @Test void generatesAreaHouseholdAndVehicleDebts() {
        for(String unit : new String[]{"m2","ho","xe"}) {
            reset(repo);
            when(repo.insertCampaign(anyString(),anyLong(),anyInt(),anyInt(),any())).thenReturn(1L);
            when(repo.feeType(2)).thenReturn(Map.of("category","MANDATORY","unit",unit,"unit_price",new BigDecimal("10")));
            when(repo.activeHouseholds()).thenReturn(java.util.List.of(Map.of("id",3L,"area",new BigDecimal("75.50"),"vehicleCount",2)));
            service.saveCampaign(null,Map.of("campaignName","Test","feeTypeId",2,"billingMonth",1,"billingYear",2026,"dueDate","2026-01-31"));
            verify(repo).insertRecords(1,3,new BigDecimal(unit.equals("m2")?"755.00":unit.equals("xe")?"20.00":"10.00"));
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
}