package vn.bluemoon.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.bluemoon.security.TenantUserDetails;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FeeManagementRepositoryTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final FeeManagementRepository repo = new FeeManagementRepository(jdbc);

    @BeforeEach void setTenant() {
        var user = new TenantUserDetails("manager", "", 7L, true, List.of());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, "", user.getAuthorities()));
    }
    @AfterEach void clearTenant() { SecurityContextHolder.clearContext(); }

    @Test void historyExportAndAggregateUseIdenticalPayerAndTenantFiltersButOnlyHistoryIsCapped() {
        repo.paymentHistory("  Nguyễn Văn An  ", "2026-12-01", "2026-12-02", "bank_transfer", 3L, 10L, " A101 ");
        repo.exportPayments("  Nguyễn Văn An  ", "2026-12-01", "2026-12-02", "bank_transfer", 3L, 10L, " A101 ");
        repo.paymentTotals("  Nguyễn Văn An  ", "2026-12-01", "2026-12-02", "bank_transfer", 3L, 10L, " A101 ");
        var calls = List.copyOf(mockingDetails(jdbc).getInvocations());
        assertEquals(3, calls.size());
        String history = (String) calls.get(0).getArgument(0);
        String export = (String) calls.get(1).getArgument(0);
        String totals = (String) calls.get(2).getArgument(0);
        assertTrue(history.endsWith(" ORDER BY p.payment_date DESC,p.id DESC LIMIT 1000"));
        assertFalse(export.contains("LIMIT"));
        assertFalse(totals.contains("LIMIT"));
        assertTrue(totals.contains("COUNT(*) AS transactionCount"));
        assertTrue(totals.contains("SUM(p.amount)"));
        assertTrue(history.contains("LOWER(p.payer_name) LIKE ?"));
        assertTrue(history.contains("p.payer_name AS payerName"));
        assertTrue(history.contains("fr.building_id=p.building_id"));
        assertTrue(history.contains("fr.building_id=7"));
        String criteria = totals.substring(totals.indexOf(" FROM payments"));
        assertEquals(criteria + " ORDER BY p.payment_date DESC,p.id DESC", export.substring(export.indexOf(" FROM payments")));
        assertEquals(export + " LIMIT 1000", history);
        Object[] expected = {"%nguyễn văn an%", "%nguyễn văn an%", "%nguyễn văn an%", "%nguyễn văn an%", "%nguyễn văn an%",
                "2026-12-01 00:00:00", "2026-12-02", "BANK_TRANSFER", 3L, 10L, "A101"};
        for (var call : calls) assertArrayEquals(expected, (Object[]) call.getRawArguments()[1]);
    }

    @Test void memberLookupRequiresTheSelectedHouseholdAndAuthenticatedBuilding() {
        repo.paymentMember(2L, 10L);
        verify(jdbc).queryForMap("SELECT r.id,r.full_name FROM residents r WHERE r.id=? AND r.household_id=? AND r.building_id=7 FOR UPDATE", 2L, 10L);
        repo.paymentMembers(50L);
        var call = List.copyOf(mockingDetails(jdbc).getInvocations()).get(1);
        String sql = call.getArgument(0);
        assertTrue(sql.contains("fr.household_id=r.household_id AND fr.building_id=r.building_id"));
        assertTrue(sql.contains("WHERE fr.id=? AND fr.building_id=7"));
        assertArrayEquals(new Object[]{50L}, (Object[]) call.getRawArguments()[1]);
    }

    @Test void paymentInheritsTheDebtBuildingAndStoresThePayerSnapshot() {
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(1);
        when(jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class)).thenReturn(90L);
        assertEquals(90L, repo.addPayment(50L, new BigDecimal("25.50"), "BANK_TRANSFER", "Nguyễn Văn An", "Nộp thay", 4L));
        verify(jdbc).update("INSERT INTO payments(building_id,fee_record_id,amount,payment_method,payer_name,note,created_by) SELECT fr.building_id,fr.id,?,?,?,?,? FROM fee_records fr WHERE fr.id=? AND fr.building_id=7",
                new BigDecimal("25.50"), "BANK_TRANSFER", "Nguyễn Văn An", "Nộp thay", 4L, 50L);
    }

    @Test void cannotInsertAPaymentForAnInaccessibleRecord() {
        assertThrows(EmptyResultDataAccessException.class,
                () -> repo.addPayment(50L, BigDecimal.ONE, "CASH", "An", "", 4L));
        verify(jdbc, never()).queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test void balanceUpdatesAndPaymentReadsStayWithinTheTenant() {
        repo.updateRecord(50L, new BigDecimal("80"), "PARTIAL");
        verify(jdbc).update("UPDATE fee_records SET amount_paid=?,status=? WHERE id=? AND fee_records.building_id=7", new BigDecimal("80"), "PARTIAL", 50L);
        repo.payment(90L);
        String sql = List.copyOf(mockingDetails(jdbc).getInvocations()).get(1).getArgument(0);
        assertTrue(sql.contains("p.payer_name AS payerName"));
        assertTrue(sql.endsWith("WHERE p.id=? AND p.building_id=7"));
    }
}