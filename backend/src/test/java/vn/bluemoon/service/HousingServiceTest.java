package vn.bluemoon.service;

import org.junit.jupiter.api.Test;
import vn.bluemoon.repository.HousingRepository;
import vn.bluemoon.exception.BusinessException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HousingServiceTest {
    private final HousingRepository repo=mock(HousingRepository.class);
    private final HousingService service=new HousingService(repo);
    @Test void reassignsOwnerOnlyAfterLockingAndValidatingTheHouseholdMember() {
        when(repo.lock("households",10L)).thenReturn(Map.of("status","ACTIVE"));
        when(repo.lock("residents",2L)).thenReturn(Map.of("household_id",10L,"full_name","Nguyễn Văn An"));
        Map<String,Object> updated=Map.of("id",2L,"relation_to_owner","Chủ hộ");
        when(repo.get("residents",2L)).thenReturn(updated);

        assertEquals(updated,service.changeOwner(10L,2L));

        var order=inOrder(repo);
        order.verify(repo).lock("households",10L);
        order.verify(repo).lock("residents",2L);
        order.verify(repo).changeOwner(10L,2L,"Nguyễn Văn An");
        order.verify(repo).get("residents",2L);
        verifyNoMoreInteractions(repo);
    }
    @Test void rejectsAnOwnerFromAnotherFamilyWithoutWriting() {
        when(repo.lock("households",10L)).thenReturn(Map.of("status","ACTIVE"));
        when(repo.lock("residents",2L)).thenReturn(Map.of("household_id",20L));
        assertThrows(BusinessException.class,()->service.changeOwner(10L,2L));
        verify(repo,never()).changeOwner(anyLong(),anyLong(),anyString());
    }
    @Test void rejectsOwnerChangesForMovedOutHouseholds() {
        when(repo.lock("households",10L)).thenReturn(Map.of("status","MOVED_OUT"));
        assertThrows(BusinessException.class,()->service.changeOwner(10L,2L));
        verify(repo).lock("households",10L);
        verifyNoMoreInteractions(repo);
    }
    @Test void rejectsUnknownResource() { assertThrows(BusinessException.class,()->service.list("users")); verifyNoInteractions(repo); }
    @Test void rejectsInvalidArea() {
        assertThrows(BusinessException.class,()->service.save("apartments",null,Map.of("apartment_code","X","floor",1,"area",-1,"room_type","2PN","status","VACANT")));
        verify(repo,never()).save(anyString(),any(),any());
    }
    @Test void rejectsOccupiedApartment() {
        when(repo.lock("apartments",1)).thenReturn(Map.of("status","OCCUPIED"));
        when(repo.count(contains("status='ACTIVE'"),any(),any())).thenReturn(1);
        assertThrows(BusinessException.class,()->service.save("households",null,Map.of("household_code","HK","apartment_id",1,"status","ACTIVE")));
        verify(repo,never()).save(anyString(),any(),any());
    }
    @Test void createsHouseholdAndInitialOwnerWithOptionalDetailsLeftEmpty() {
        when(repo.lock("apartments",1L)).thenReturn(Map.of("status","VACANT"));
        when(repo.save(eq("households"),isNull(),any())).thenReturn(7L);
        when(repo.get("households",7L)).thenReturn(Map.of("id",7L,"owner_name","Nguyễn Văn An"));
        when(repo.count(contains("status='ACTIVE'"),any(),any())).thenReturn(0);

        service.save("households",null,Map.of("household_code","HK7","apartment_id",1,"owner_name","Nguyễn Văn An","move_in_date","2026-01-01","status","ACTIVE"));

        verify(repo).createInitialOwner(7L,"Nguyễn Văn An",null,null,null,LocalDate.of(2026,1,1));
    }
    @Test void rejectsInvalidTemporaryDates() {
        when(repo.lock("residents",1)).thenReturn(Map.of("id",1));
        assertThrows(BusinessException.class,()->service.save("temporary",null,Map.of("resident_id",1,"type","TAM_TRU","from_date","2026-12-02","to_date","2026-12-01")));
        verify(repo,never()).save(anyString(),any(),any());
    }
    @Test void historyCannotBeOverwritten() {
        when(repo.lock("population_changes",1)).thenReturn(Map.of("id",1));
        assertThrows(BusinessException.class,()->service.save("changes",1L,Map.of()));
        verify(repo,never()).save(anyString(),any(),any());
    }
    @Test void updatesPhoneWithAnUnchangedMoveInDateFromTheApi() {
        Map<String,Object> household=Map.of("id",2L,"household_code","HK002","apartment_id",1L,"owner_name","Nguyễn Văn An","phone","0901234561","move_in_date","2024-01-15","status","ACTIVE");
        when(repo.lock("households",2L)).thenReturn(household);
        when(repo.lock("apartments",1L)).thenReturn(Map.of("status","OCCUPIED"));
        when(repo.save(eq("households"),eq(2L),any())).thenReturn(2L);
        Map<String,Object> request=new LinkedHashMap<>(household);
        request.put("phone","0901234562");
        when(repo.get("households",2L)).thenReturn(request);

        assertEquals(request,service.save("households",2L,request));

        verify(repo).save(eq("households"),eq(2L),argThat(values ->
                LocalDate.of(2024,1,15).equals(values.get("move_in_date")) && "0901234562".equals(values.get("phone"))));
    }
    @Test void stillRejectsInvalidMoveInDates() {
        when(repo.lock("apartments",1L)).thenReturn(Map.of("status","VACANT"));
        for(String moveInDate : new String[]{"","2024-02-30","not-a-date","2024-01-15T00:00:00.000Z"}) {
            BusinessException error=assertThrows(BusinessException.class,()->service.save("households",null,
                    Map.of("household_code","HK001","apartment_id",1L,"owner_name","Nguyễn Văn An","move_in_date",moveInDate,"status","ACTIVE")));
            assertEquals("Ngày move_in_date không hợp lệ.",error.getMessage());
        }
        verify(repo,never()).save(anyString(),any(),any());
    }
}