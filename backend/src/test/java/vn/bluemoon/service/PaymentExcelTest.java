package vn.bluemoon.service;

import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import vn.bluemoon.repository.FeeManagementRepository;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentExcelTest {
    static Map<String,Object> payment(long id, String payer) {
        Map<String,Object> row = new LinkedHashMap<>(Map.of(
                "paymentId", id, "householdCode", "HK001", "apartmentCode", "A101",
                "ownerName", "Chủ hộ hiện tại", "feeName", "Phí quản lý", "campaignName", "Tháng 12",
                "billingMonth", 12, "billingYear", 2026, "paymentAmount", new BigDecimal("12.50"), "paymentMethod", "BANK_TRANSFER"));
        row.put("payerName", payer);
        row.put("paymentDate", "2026-12-12 09:30:00");
        row.put("createdByUsername", "manager");
        row.put("note", "Nộp thay gia đình");
        return row;
    }

    @Test void separatesActualPayerFromCurrentHeadAndKeepsAmountsNumeric() throws Exception {
        try (var workbook = new XSSFWorkbook()) {
            PaymentExcel.addSheet(workbook, List.of(payment(1L, "Nguyễn Văn An"), payment(2L, null), payment(3L, "   ")));
            var sheet = workbook.getSheet("Giao dich");
            assertEquals("Chủ hộ", sheet.getRow(0).getCell(3).getStringCellValue());
            assertEquals("Người nộp/chuyển tiền", sheet.getRow(0).getCell(4).getStringCellValue());
            assertEquals("Chủ hộ hiện tại", sheet.getRow(1).getCell(3).getStringCellValue());
            assertEquals("Nguyễn Văn An", sheet.getRow(1).getCell(4).getStringCellValue());
            assertEquals("Chưa ghi nhận", sheet.getRow(2).getCell(4).getStringCellValue());
            assertEquals("Chưa ghi nhận", sheet.getRow(3).getCell(4).getStringCellValue());
            assertEquals(CellType.NUMERIC, sheet.getRow(1).getCell(8).getCellType());
            assertEquals(12.5, sheet.getRow(1).getCell(8).getNumericCellValue());
            assertEquals("Chuyển khoản", sheet.getRow(1).getCell(9).getStringCellValue());
            assertEquals("manager", sheet.getRow(1).getCell(11).getStringCellValue());
            assertEquals(37.5, sheet.getRow(4).getCell(8).getNumericCellValue());
        }
    }

    @Test void historyExportIncludesMoreThanOneThousandRowsWithTheSameFilters() throws Exception {
        var repo = mock(FeeManagementRepository.class);
        var service = new FeeManagementService(repo);
        List<Map<String,Object>> rows = IntStream.rangeClosed(1, 1001).mapToObj(i -> payment(i, "Nguyễn Văn An")).toList();
        when(repo.exportPayments("An", "2026-12-01", "2026-12-12", "BANK_TRANSFER", 3L, 10L, "A101")).thenReturn(rows);

        byte[] file = service.exportPayments("An", "2026-12-01", "2026-12-12", "BANK_TRANSFER", 3L, 10L, "A101");

        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            var sheet = workbook.getSheet("Giao dich");
            assertEquals(1003, sheet.getPhysicalNumberOfRows());
            assertEquals("1001", sheet.getRow(1001).getCell(0).getStringCellValue());
            assertEquals(12512.5, sheet.getRow(1002).getCell(8).getNumericCellValue());
        }
        verify(repo).exportPayments("An", "2026-12-01", "2026-12-12", "BANK_TRANSFER", 3L, 10L, "A101");
        verifyNoMoreInteractions(repo);
    }

    @Test void emptyHistoryStillExportsHeadersAndANumericZeroTotal() throws Exception {
        try (var workbook = new XSSFWorkbook()) {
            PaymentExcel.addSheet(workbook, List.of());
            var sheet = workbook.getSheet("Giao dich");
            assertEquals(2, sheet.getPhysicalNumberOfRows());
            assertEquals(CellType.NUMERIC, sheet.getRow(1).getCell(8).getCellType());
            assertEquals(0, sheet.getRow(1).getCell(8).getNumericCellValue());
        }
    }
}