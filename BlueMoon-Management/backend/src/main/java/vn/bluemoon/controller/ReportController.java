package vn.bluemoon.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.bluemoon.common.ApiResponse;
import vn.bluemoon.service.FeeService;
import vn.bluemoon.service.ReportService;
import vn.bluemoon.service.PaymentService;
import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ReportController {
    private final FeeService fees;
    private final PaymentService payments;
    private final ReportService reports;
    public ReportController(FeeService fees, PaymentService payments, ReportService reports) {
        this.fees=fees; this.payments=payments; this.reports=reports;
    }
    @GetMapping("/dashboard/summary")
    public ApiResponse<?> dashboard() { return ApiResponse.ok("Dữ liệu tổng quan.",fees.dashboard()); }
    @GetMapping("/fees/options")
    public ApiResponse<?> options() { return ApiResponse.ok("Danh mục bộ lọc.",fees.options()); }
    @GetMapping("/fee-records")
    public ApiResponse<?> fees(@RequestParam Map<String,String> params) {
        return ApiResponse.ok("Tình trạng thu phí.",fees.list(params));
    }
    @GetMapping("/statistics/fees")
    public ApiResponse<?> statistics(@RequestParam Map<String,String> params) {
        return ApiResponse.ok("Thống kê các khoản thu.",fees.statistics(params));
    }
    @GetMapping("/fee-records/{id}")
    public ApiResponse<?> fee(@PathVariable long id,@RequestParam Map<String,String> params) { return ApiResponse.ok("Chi tiết khoản phải thu.",fees.detail(id,params)); }
    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<?> payment(@RequestBody PaymentService.PaymentRequest body, Principal principal) {
        return ApiResponse.ok("Ghi nhận thanh toán thành công.",payments.record(body,principal.getName()));
    }
    @GetMapping("/payments")
    public ApiResponse<?> history(@RequestParam Map<String,String> params) {
        return ApiResponse.ok("Lịch sử thu phí.",payments.history(params));
    }
    @GetMapping("/payments/{id}")
    public ApiResponse<?> paymentDetail(@PathVariable long id) { return ApiResponse.ok("Chi tiết giao dịch.",payments.detail(id)); }
    @GetMapping("/search")
    public ApiResponse<?> search(@RequestParam(defaultValue="ALL") String type,
                                @RequestParam(defaultValue="") String keyword,
                                @RequestParam(defaultValue="ALL") String status,
                                @RequestParam Map<String,String> params) {
        return ApiResponse.ok("Kết quả tra cứu.",reports.searchAll(type,keyword,status,vn.bluemoon.service.PageRequest.from(params)));
    }
    @GetMapping("/search/{type}/{id}")
    public ApiResponse<?> searchDetail(@PathVariable String type,@PathVariable long id) {
        return ApiResponse.ok("Thông tin chi tiết.",reports.detail(type,id));
    }
}
