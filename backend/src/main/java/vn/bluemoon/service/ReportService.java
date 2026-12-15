package vn.bluemoon.service;

import org.springframework.stereotype.Service;
import vn.bluemoon.repository.ReportRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;
import java.util.LinkedHashSet;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import vn.bluemoon.exception.BusinessException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Collections;

@SuppressWarnings({"rawtypes", "unchecked"})
@Service
public class ReportService {

    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public Map getDashboardSummary() {
        Map apartmentStats = reportRepository.getApartmentStats();
        Map residentStats = reportRepository.getResidentStats();
        Map feeStats = reportRepository.getOverallFeeStats();

        long totalApts = ((Number) apartmentStats.get("totalApartments")).longValue();
        long occupiedApts = ((Number) apartmentStats.get("occupiedApartments")).longValue();
        double occupancyRate = totalApts > 0
                ? BigDecimal.valueOf(occupiedApts * 100.0 / totalApts).setScale(1, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        BigDecimal totalDue = reportRepository.toBigDecimal(feeStats.get("totalAmountDue"));
        BigDecimal totalPaid = reportRepository.toBigDecimal(feeStats.get("totalAmountPaid"));
        double collectionRate = totalDue.compareTo(BigDecimal.ZERO) > 0
                ? totalPaid.multiply(BigDecimal.valueOf(100)).divide(totalDue, 1, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        Map result = new LinkedHashMap();
        result.put("apartments", apartmentStats);
        result.put("occupancyRate", occupancyRate);
        result.put("residents", residentStats);
        result.put("fees", feeStats);
        Map voluntaryStats = reportRepository.getVoluntaryContributionStats();
        BigDecimal voluntaryPaid = reportRepository.toBigDecimal(voluntaryStats.get("totalAmount"));
        BigDecimal totalCollected = totalPaid.add(voluntaryPaid);
        double voluntaryRate = totalCollected.signum() > 0
                ? voluntaryPaid.multiply(BigDecimal.valueOf(100)).divide(totalCollected, 1, RoundingMode.HALF_UP).doubleValue()
                : 0.0;
        voluntaryStats.put("completionRate", voluntaryRate);
        result.put("voluntaryContributions", voluntaryStats);
        result.put("collectionRate", collectionRate);
        result.put("campaignSummaries", reportRepository.getCampaignStatistics(null, null, "ALL", "ALL", null, null, null));
        result.put("recentPayments", reportRepository.getRecentPayments(5));
        return result;
    }

    public Map searchAll(String type, String keyword, String status) {
        String searchType = (type == null || type.isBlank()) ? "ALL" : type.trim().toUpperCase();
        Map result = new LinkedHashMap();

        if ("ALL".equals(searchType) || "APARTMENT".equals(searchType)) {
            result.put("apartments", reportRepository.searchApartments(keyword, status));
        }
        if ("ALL".equals(searchType) || "HOUSEHOLD".equals(searchType)) {
            result.put("households", reportRepository.searchHouseholds(keyword, status));
        }
        if ("ALL".equals(searchType) || "RESIDENT".equals(searchType)) {
            result.put("residents", reportRepository.searchResidents(keyword, status));
        }
        if ("ALL".equals(searchType) || "FEE".equals(searchType)) {
            result.put("feeRecords", reportRepository.searchFeeRecords(keyword, status));
        }
        return result;
    }

    public Map getFeeStatistics(Integer month, Integer year, String category, String status,
                                Long campaignId, String householdCode, String apartmentCode) {
        List campaigns = reportRepository.getCampaignStatistics(month, year, category, status, campaignId, householdCode, apartmentCode);
        List details = reportRepository.getHouseholdFeeDetails(month, year, category, status, campaignId, householdCode, apartmentCode);

        BigDecimal totalDue = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal totalRemaining = BigDecimal.ZERO;
        BigDecimal mandatoryRemaining = BigDecimal.ZERO;
        long paidCount = 0;
        long partialCount = 0;
        long unpaidCount = 0;

        for (Object item : details) {
            Map row = (Map) item;
            totalDue = totalDue.add(reportRepository.toBigDecimal(row.get("amountDue")));
            totalPaid = totalPaid.add(reportRepository.toBigDecimal(row.get("amountPaid")));
            totalRemaining = totalRemaining.add(reportRepository.toBigDecimal(row.get("amountRemaining")));

            if ("MANDATORY".equals(row.get("category"))) {
                mandatoryRemaining = mandatoryRemaining.add(reportRepository.toBigDecimal(row.get("amountRemaining")));
            }

            String rowStatus = String.valueOf(row.get("status"));
            if ("PAID".equals(rowStatus)) paidCount++;
            else if ("PARTIAL".equals(rowStatus)) partialCount++;
            else if ("UNPAID".equals(rowStatus)) unpaidCount++;
        }

        double completionRate = totalDue.compareTo(BigDecimal.ZERO) > 0
                ? totalPaid.multiply(BigDecimal.valueOf(100)).divide(totalDue, 1, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        for (Object item : campaigns) {
            Map c = (Map) item;
            BigDecimal cDue = reportRepository.toBigDecimal(c.get("totalDue"));
            BigDecimal cPaid = reportRepository.toBigDecimal(c.get("totalPaid"));
            double rate = cDue.compareTo(BigDecimal.ZERO) > 0
                    ? cPaid.multiply(BigDecimal.valueOf(100)).divide(cDue, 1, RoundingMode.HALF_UP).doubleValue()
                    : 0.0;
            c.put("completionRate", rate);
        }

        Map summary = new LinkedHashMap();
        summary.put("totalDue", totalDue);
        summary.put("totalPaid", totalPaid);
        summary.put("totalRemaining", totalRemaining);
        summary.put("mandatoryRemaining", mandatoryRemaining);
        summary.put("voluntaryRemaining", totalRemaining.subtract(mandatoryRemaining));
        summary.put("completionRate", completionRate);
        summary.put("paidCount", paidCount);
        summary.put("partialCount", partialCount);
        summary.put("unpaidCount", unpaidCount);

        Map result = new LinkedHashMap();
        result.put("summary", summary);
        result.put("campaigns", campaigns);
        result.put("details", details);
        return result;
    }

    public byte[] exportFeeStatistics(List<Long> campaignIds, Integer month, Integer year) {
        if (campaignIds == null || campaignIds.isEmpty()) {
            throw new BusinessException("Vui lòng chọn ít nhất một khoản phí để xuất.");
        }
        if (campaignIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new BusinessException("Danh sách khoản phí không hợp lệ.");
        }
        List<Map<String, Object>> campaigns = reportRepository.exportCampaigns(campaignIds, month, year);
        if (campaigns.size() != new LinkedHashSet<>(campaignIds).size()) {
            throw new BusinessException("Khoản phí không tồn tại hoặc không thuộc phạm vi được phép.", HttpStatus.NOT_FOUND);
        }
        List<Map<String, Object>> sourceRows = reportRepository.exportFeeRows(campaignIds, month, year);
        LinkedHashSet<Long> campaignOrder = new LinkedHashSet<>();
        Map<Long, String> headers = new LinkedHashMap<>();
        for (Map<String, Object> campaign : campaigns) {
            Long id = ((Number) campaign.get("id")).longValue();
            campaignOrder.add(id);
            headers.put(id, String.valueOf(campaign.get("feeName")) + " (" + campaign.get("billingMonth") + "/" + campaign.get("billingYear") + ")");
        }
        Map<String, Map<Long, BigDecimal>> grouped = new LinkedHashMap<>();
        Map<String, String[]> identity = new LinkedHashMap<>();
        for (Map<String, Object> row : sourceRows) {
            String key = String.valueOf(row.get("apartmentCode"));
            grouped.computeIfAbsent(key, ignored -> new LinkedHashMap<>()).put(((Number) row.get("campaignId")).longValue(), reportRepository.toBigDecimal(row.get("amountDue")));
            identity.putIfAbsent(key, new String[]{String.valueOf(row.get("ownerName")), String.valueOf(row.get("floor"))});
        }
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Khoan thu");
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            Font font = workbook.createFont(); font.setBold(true); font.setColor(IndexedColors.WHITE.getIndex()); headerStyle.setFont(font);
            var header = sheet.createRow(0);
            String[] fixed = {"STT", "Tên", "Số phòng", "Tầng"};
            for (int i = 0; i < fixed.length; i++) { Cell cell = header.createCell(i); cell.setCellValue(fixed[i]); cell.setCellStyle(headerStyle); }
            int column = fixed.length;
            for (Long id : campaignOrder) { Cell cell = header.createCell(column++); cell.setCellValue(headers.get(id)); cell.setCellStyle(headerStyle); }
            int rowNumber = 1;
            Map<Long, BigDecimal> totals = new LinkedHashMap<>();
            for (Map.Entry<String, Map<Long, BigDecimal>> entry : grouped.entrySet()) {
                var row = sheet.createRow(rowNumber++); String[] info = identity.get(entry.getKey());
                row.createCell(0).setCellValue(rowNumber - 1); row.createCell(1).setCellValue(info[0]); row.createCell(2).setCellValue(entry.getKey()); row.createCell(3).setCellValue(Integer.parseInt(info[1]));
                column = fixed.length;
                for (Long id : campaignOrder) { BigDecimal amount = entry.getValue().getOrDefault(id, BigDecimal.ZERO); row.createCell(column++).setCellValue(amount.doubleValue()); totals.merge(id, amount, BigDecimal::add); }
            }
            var total = sheet.createRow(rowNumber); total.createCell(0).setCellValue("TỔNG"); total.getCell(0).setCellStyle(headerStyle);
            column = fixed.length; for (Long id : campaignOrder) { Cell cell = total.createCell(column++); cell.setCellValue(totals.getOrDefault(id, BigDecimal.ZERO).doubleValue()); cell.setCellStyle(headerStyle); }
            sheet.createFreezePane(0, 1); sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(0, Math.max(0, rowNumber - 1), 0, column - 1));
            for (int i = 0; i < column; i++) sheet.autoSizeColumn(i);
            PaymentExcel.addSheet(workbook, reportRepository.exportPaymentRows(campaignIds, month, year));
            workbook.write(output); return output.toByteArray();
        } catch (IOException ex) { throw new BusinessException("Không thể tạo file Excel.", HttpStatus.INTERNAL_SERVER_ERROR); }
    }
}