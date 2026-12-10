package vn.bluemoon.service;

import org.junit.jupiter.api.Test;
import vn.bluemoon.repository.HousingRepository;
import vn.bluemoon.exception.BusinessException;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HousingServiceTest {
    private final HousingRepository repo=mock(HousingRepository.class);
    private final HousingService service=new HousingService(repo);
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
}