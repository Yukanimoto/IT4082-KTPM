package vn.bluemoon.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.bluemoon.service.ReportService;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ContentDisposition;

@SuppressWarnings({"rawtypes", "unchecked"})
@RestController
@RequestMapping("/api")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/dashboard/summary")
    public ResponseEntity getDashboardSummary() {
        return ok("Lấy dữ liệu Dashboard thành công.", reportService.getDashboardSummary());
    }

    @GetMapping("/search")
    public ResponseEntity search(
            @RequestParam(defaultValue = "ALL") String type,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String status
    ) {
        return ok("Tra cứu thông tin thành công.", reportService.searchAll(type, keyword, status));
    }

    @GetMapping("/statistics/fees")
    public ResponseEntity getFeeStatistics(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(defaultValue = "ALL") String category,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(required = false) Long campaignId,
            @RequestParam(required = false) String householdCode,
            @RequestParam(required = false) String apartmentCode
    ) {
        return ok("Thống kê khoản thu thành công.", reportService.getFeeStatistics(month, year, category, status, campaignId, householdCode, apartmentCode));
    }

    @PostMapping(value = "/statistics/fees/export", produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public ResponseEntity<byte[]> exportFeeStatistics(@RequestBody Map<String, Object> request) {
        List<Long> campaignIds = ((List<?>) request.getOrDefault("campaignIds", List.of())).stream().map(value -> Long.valueOf(value.toString())).toList();
        Integer month = request.get("billingMonth") == null ? null : Integer.valueOf(request.get("billingMonth").toString());
        Integer year = request.get("billingYear") == null ? null : Integer.valueOf(request.get("billingYear").toString());
        byte[] file = reportService.exportFeeStatistics(campaignIds, month, year);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("thong-ke-khoan-thu.xlsx").build());
        return ResponseEntity.ok().headers(headers).body(file);
    }

    private ResponseEntity ok(String message, Object data) {
        Map body = new LinkedHashMap();
        body.put("success", true);
        body.put("message", message);
        body.put("data", data);
        return ResponseEntity.ok(body);
    }
}