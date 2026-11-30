package vn.bluemoon.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.bluemoon.service.ReportService;

import java.util.LinkedHashMap;
import java.util.Map;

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
            @RequestParam(defaultValue = "ALL") String status
    ) {
        return ok("Thống kê khoản thu thành công.", reportService.getFeeStatistics(month, year, category, status));
    }

    private ResponseEntity ok(String message, Object data) {
        Map body = new LinkedHashMap();
        body.put("success", true);
        body.put("message", message);
        body.put("data", data);
        return ResponseEntity.ok(body);
    }
}