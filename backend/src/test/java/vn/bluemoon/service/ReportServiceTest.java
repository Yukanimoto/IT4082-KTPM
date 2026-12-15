package vn.bluemoon.service;

import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import vn.bluemoon.exception.BusinessException;
import vn.bluemoon.repository.ReportRepository;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportServiceTest {
    private final ReportRepository repo = mock(ReportRepository.class);
    private final ReportService service = new ReportService(repo);

    @Test void retainsOriginalReceivableSheetAndAddsPayerTransactionsForTheSelectedCampaignPeriod() throws Exception {
        List<Long> ids = List.of(3L);
        when(repo.exportCampaigns(ids, 12, 2026)).thenReturn(List.of(Map.of("id", 3L, "feeName", "Phí quản lý", "billingMonth", 12, "billingYear", 2026)));
        when(repo.exportFeeRows(ids, 12, 2026)).thenReturn(List.of(Map.of("ownerName", "Chủ hộ hiện tại", "apartmentCode", "A101", "floor", 1, "campaignId", 3L, "amountDue", new BigDecimal("100.00"))));
        when(repo.toBigDecimal(new BigDecimal("100.00"))).thenReturn(new BigDecimal("100.00"));
        when(repo.exportPaymentRows(ids, 12, 2026)).thenReturn(List.of(PaymentExcelTest.payment(50L, "Nguyễn Văn An")));

        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(service.exportFeeStatistics(ids, 12, 2026)))) {
            assertEquals(2, workbook.getNumberOfSheets());
            assertEquals("Khoan thu", workbook.getSheetName(0));
            var summary = workbook.getSheetAt(0);
            assertEquals("Chủ hộ hiện tại", summary.getRow(1).getCell(1).getStringCellValue());
            assertEquals("Phí quản lý (12/2026)", summary.getRow(0).getCell(4).getStringCellValue());
            assertEquals(CellType.NUMERIC, summary.getRow(1).getCell(4).getCellType());
            assertEquals(100, summary.getRow(1).getCell(4).getNumericCellValue());
            assertEquals(100, summary.getRow(2).getCell(4).getNumericCellValue());
            var transactions = workbook.getSheet("Giao dich");
            assertEquals("Nguyễn Văn An", transactions.getRow(1).getCell(4).getStringCellValue());
            assertEquals(12.5, transactions.getRow(1).getCell(8).getNumericCellValue());
        }
        verify(repo).exportPaymentRows(ids, 12, 2026);
    }

    @Test void refusesNonexistentOrOtherTenantCampaignsBeforeReadingAnyTransactions() {
        when(repo.exportCampaigns(List.of(999L), null, null)).thenReturn(List.of());
        assertThrows(BusinessException.class, () -> service.exportFeeStatistics(List.of(999L), null, null));
        verify(repo).exportCampaigns(List.of(999L), null, null);
        verifyNoMoreInteractions(repo);
    }
}