package vn.bluemoon.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.bluemoon.security.TenantUserDetails;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportRepositoryTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final ReportRepository repo = new ReportRepository(jdbc);

    @BeforeEach void setTenant() {
        var user = new TenantUserDetails("manager", "", 7L, true, List.of());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, "", user.getAuthorities()));
    }
    @AfterEach void clearTenant() { SecurityContextHolder.clearContext(); }

    @Test void transactionExportUsesStoredPayerAndScopesEveryJoinedBusinessTable() {
        repo.exportPaymentRows(List.of(3L, 4L), 12, 2026);
        var call = List.copyOf(mockingDetails(jdbc).getInvocations()).getFirst();
        String sql = call.getArgument(0);
        assertTrue(sql.contains("h.owner_name AS ownerName,p.payer_name AS payerName"));
        assertFalse(sql.contains("residents"));
        assertFalse(sql.contains("LIMIT"));
        assertTrue(sql.contains("WHERE fc.id IN (?,?) AND fc.billing_month=? AND fc.billing_year=?"));
        for (String alias : List.of("p", "fr", "fc", "ft", "h", "a")) assertTrue(sql.contains(" AND " + alias + ".building_id=?"));
        assertArrayEquals(new Object[]{3L, 4L, 12, 2026, 7L, 7L, 7L, 7L, 7L, 7L}, (Object[]) call.getRawArguments()[1]);
    }

    @Test void selectedCampaignsAndReceivableSummaryAreAlsoTenantScoped() {
        repo.exportCampaigns(List.of(3L), null, 2026);
        repo.exportFeeRows(List.of(3L), null, 2026);
        var calls = List.copyOf(mockingDetails(jdbc).getInvocations());
        assertTrue(((String) calls.get(0).getArgument(0)).contains("AND fc.building_id=? AND ft.building_id=?"));
        assertArrayEquals(new Object[]{3L, 2026, 7L, 7L}, (Object[]) calls.get(0).getRawArguments()[1]);
        assertTrue(((String) calls.get(1).getArgument(0)).contains("AND fr.building_id=? AND fc.building_id=? AND ft.building_id=? AND h.building_id=? AND a.building_id=?"));
        assertArrayEquals(new Object[]{3L, 2026, 7L, 7L, 7L, 7L, 7L}, (Object[]) calls.get(1).getRawArguments()[1]);
    }
}