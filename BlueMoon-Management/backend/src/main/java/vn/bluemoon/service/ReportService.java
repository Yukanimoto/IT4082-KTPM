package vn.bluemoon.service;

import org.springframework.stereotype.Service;
import vn.bluemoon.repository.ReportRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
        result.put("collectionRate", collectionRate);
        List campaigns = reportRepository.getCampaignStatistics(null, null, "ALL", "ALL");
        for (Object item : campaigns) {
            Map campaign = (Map) item;
            BigDecimal due = reportRepository.toBigDecimal(campaign.get("totalDue"));
            BigDecimal paid = reportRepository.toBigDecimal(campaign.get("totalPaid"));
            campaign.put("completionRate", due.signum() > 0
                    ? paid.multiply(BigDecimal.valueOf(100)).divide(due, 1, RoundingMode.HALF_UP).doubleValue()
                    : 0.0);
        }
        result.put("campaignSummaries", campaigns);
        result.put("recentCampaigns", reportRepository.getRecentCampaigns());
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

    public Map getFeeStatistics(Integer month, Integer year, String category, String status) {
        List campaigns = reportRepository.getCampaignStatistics(month, year, category, status);
        List details = reportRepository.getHouseholdFeeDetails(month, year, category, status);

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
}
