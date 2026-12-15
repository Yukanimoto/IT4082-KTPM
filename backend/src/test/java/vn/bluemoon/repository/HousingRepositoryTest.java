package vn.bluemoon.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import vn.bluemoon.security.TenantUserDetails;
import tools.jackson.databind.json.JsonMapper;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HousingRepositoryTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final HousingRepository repo = new HousingRepository(jdbc);

    @AfterEach void clearTenant() { SecurityContextHolder.clearContext(); }

    @Test void listsMoveInDateWithoutTimeOrTimezoneConversion() {
        Date moveInDate = Date.valueOf("2024-01-15");
        Map<String,Object> row = Map.of("id", 1L, "move_in_date", moveInDate);
        when(jdbc.queryForList("SELECT * FROM households WHERE 1=1 ORDER BY id DESC")).thenReturn(List.of(row));

        Map<String,Object> result = repo.list("households").getFirst();

        assertEquals("2024-01-15", result.get("move_in_date"));
        assertEquals(1L, result.get("id"));
        assertTrue(JsonMapper.builder().build().writeValueAsString(result).contains("\"move_in_date\":\"2024-01-15\""));
        assertSame(moveInDate, row.get("move_in_date"));
    }

    @Test void normalizesBirthDateButPreservesTimestampsAndNulls() {
        Timestamp createdAt = Timestamp.valueOf("2026-12-12 10:30:00");
        Map<String,Object> row = new LinkedHashMap<>(Map.of("date_of_birth", Date.valueOf("1990-02-28"), "created_at", createdAt));
        row.put("phone", null);
        when(jdbc.queryForMap("SELECT * FROM residents WHERE id=?", 2L)).thenReturn(row);

        Map<String,Object> result = repo.get("residents", 2L);

        assertEquals("1990-02-28", result.get("date_of_birth"));
        assertSame(createdAt, result.get("created_at"));
        assertTrue(result.containsKey("phone"));
        assertNull(result.get("phone"));
    }

    @Test void normalizesDatesInLockedRows() {
        when(jdbc.queryForMap("SELECT * FROM temporary_residences WHERE id=? FOR UPDATE", 3L))
                .thenReturn(Map.of("from_date", Date.valueOf("2024-02-29"), "to_date", Date.valueOf("2024-03-01")));

        Map<String,Object> result = repo.lock("temporary_residences", 3L);

        assertEquals("2024-02-29", result.get("from_date"));
        assertEquals("2024-03-01", result.get("to_date"));
    }

    @Test void reassignsCurrentRolesInOrderWithoutChangingEndedMembershipsOrPayments() {
        var user = new TenantUserDetails("manager", "", 7L, true,
                List.of(new SimpleGrantedAuthority("ROLE_BUILDING_MANAGER")));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, "", user.getAuthorities()));

        repo.changeOwner(10L, 2L, "Nguyễn Văn An");

        var order = inOrder(jdbc);
        order.verify(jdbc).update("UPDATE residents SET relation_to_owner='Khác' WHERE household_id=? AND relation_to_owner='Chủ hộ' AND id<>? AND building_id=7", 10L, 2L);
        order.verify(jdbc).update("UPDATE residents SET relation_to_owner='Chủ hộ' WHERE household_id=? AND id=? AND building_id=7", 10L, 2L);
        order.verify(jdbc).update("UPDATE household_members SET relation_to_owner='Khác' WHERE household_id=? AND end_date IS NULL AND relation_to_owner='Chủ hộ' AND resident_id<>? AND building_id=7", 10L, 2L);
        order.verify(jdbc).update("UPDATE household_members SET relation_to_owner='Chủ hộ' WHERE household_id=? AND resident_id=? AND end_date IS NULL AND building_id=7", 10L, 2L);
        order.verify(jdbc).update("UPDATE households SET owner_name=? WHERE id=? AND building_id=7", "Nguyễn Văn An", 10L);
        verifyNoMoreInteractions(jdbc);
    }

    @Test void scopesHouseholdAndResidentLocksToTheAuthenticatedBuilding() {
        var user = new TenantUserDetails("manager", "", 7L, true, List.of());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, "", user.getAuthorities()));
        when(jdbc.queryForMap("SELECT * FROM residents WHERE id=? AND building_id=7 FOR UPDATE", 2L))
                .thenReturn(Map.of("id", 2L));

        assertEquals(2L, repo.lock("residents", 2L).get("id"));
        verify(jdbc).queryForMap("SELECT * FROM residents WHERE id=? AND building_id=7 FOR UPDATE", 2L);
    }

    @Test void addsDefaultBuildingToSuperAdminCreates() {
        var admin = new TenantUserDetails("admin", "", null, true,
                List.of(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, "", admin.getAuthorities()));
        when(jdbc.query(eq("SELECT id FROM buildings WHERE code='DEFAULT' ORDER BY id LIMIT 1"),
                org.mockito.ArgumentMatchers.<ResultSetExtractor<Long>>any())).thenReturn(3L);
        when(jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class)).thenReturn(22L);
        LinkedHashMap<String,Object> values = new LinkedHashMap<>();
        values.put("apartment_code", "A-1");

        assertEquals(22L, repo.save("apartments", null, values));
        assertEquals(3L, values.get("building_id"));
        verify(jdbc).update("INSERT INTO apartments (apartment_code,building_id) VALUES (?,?)", "A-1", 3L);
    }

    @Test void rejectsSuperAdminCreateWhenDefaultBuildingIsMissing() {
        var admin = new TenantUserDetails("admin", "", null, true,
                List.of(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, "", admin.getAuthorities()));
        when(jdbc.query(eq("SELECT id FROM buildings WHERE code='DEFAULT' ORDER BY id LIMIT 1"),
                org.mockito.ArgumentMatchers.<ResultSetExtractor<Long>>any())).thenReturn(null);

        assertThrows(IllegalStateException.class, () -> repo.save("apartments", null, new LinkedHashMap<>(Map.of("apartment_code", "A-1"))));
        verify(jdbc, never()).update(startsWith("INSERT INTO apartments"), any(Object[].class));
    }
}