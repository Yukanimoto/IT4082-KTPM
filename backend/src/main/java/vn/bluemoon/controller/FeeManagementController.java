package vn.bluemoon.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.bluemoon.common.ApiResponse;
import vn.bluemoon.service.FeeManagementService;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@RestController @RequestMapping("/api/fees")
public class FeeManagementController {
    private final FeeManagementService service; public FeeManagementController(FeeManagementService service){this.service=service;}
    @GetMapping("/types") public ResponseEntity<?> types(){return ResponseEntity.ok(ApiResponse.ok("Lấy loại phí thành công.",service.feeTypes()));}
    @PostMapping("/types") public ResponseEntity<?> createType(@RequestBody Map<String,Object> r){return ResponseEntity.ok(ApiResponse.ok("Tạo loại phí thành công.",service.saveType(null,r)));}
    @PutMapping("/types/{id}") public ResponseEntity<?> updateType(@PathVariable Long id,@RequestBody Map<String,Object> r){return ResponseEntity.ok(ApiResponse.ok("Cập nhật loại phí thành công.",service.saveType(id,r)));}
    @DeleteMapping("/types/{id}") public ResponseEntity<?> deleteType(@PathVariable long id){service.deleteType(id);return ResponseEntity.ok(ApiResponse.ok("Đã xóa loại phí."));}
    @GetMapping("/campaigns") public ResponseEntity<?> campaigns(){return ResponseEntity.ok(ApiResponse.ok("Lấy đợt thu thành công.",service.campaigns()));}
    @GetMapping("/mandatory-campaigns") public ResponseEntity<?> mandatoryCampaigns(){return ResponseEntity.ok(ApiResponse.ok("Lấy đợt thu bắt buộc thành công.",service.mandatoryCampaigns()));}
    @GetMapping("/active-households") public ResponseEntity<?> activeHouseholds(@RequestParam(required=false) Long campaignId){return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách chủ hộ thành công.",service.activeHouseholdChoices(campaignId)));}
    @GetMapping("/households/{id}/members") public ResponseEntity<?> contributionMembers(@PathVariable long id){return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách người đóng thành công.",service.contributionMembers(id)));}
    @PostMapping("/receivables") public ResponseEntity<?> createReceivable(@RequestBody Map<String,Object> r){service.createManualReceivable(r);return ResponseEntity.ok(ApiResponse.ok("Đã tạo khoản thu bắt buộc."));}
    @GetMapping("/voluntary-contributions") public ResponseEntity<?> voluntaryContributions(){return ResponseEntity.ok(ApiResponse.ok("Lấy danh sách đóng góp tự nguyện thành công.",service.voluntaryContributions()));}
    @GetMapping("/voluntary-contributions/totals") public ResponseEntity<?> voluntaryContributionTotals(){return ResponseEntity.ok(ApiResponse.ok("Lấy tổng đóng góp tự nguyện thành công.",service.voluntaryContributionTotals()));}
    @PostMapping("/voluntary-contributions") public ResponseEntity<?> addVoluntaryContribution(@RequestBody Map<String,Object> r){service.addVoluntaryContribution(r);return ResponseEntity.ok(ApiResponse.ok("Đã ghi nhận khoản đóng tự nguyện."));}
    @PostMapping("/campaigns") public ResponseEntity<?> createCampaign(@RequestBody Map<String,Object> r){return ResponseEntity.ok(ApiResponse.ok("Tạo đợt thu thành công.",service.saveCampaign(null,r)));}
    @PutMapping("/campaigns/{id}") public ResponseEntity<?> updateCampaign(@PathVariable Long id,@RequestBody Map<String,Object> r){return ResponseEntity.ok(ApiResponse.ok("Cập nhật đợt thu thành công.",service.saveCampaign(id,r)));}
    @PostMapping("/campaigns/{id}/close") public ResponseEntity<?> close(@PathVariable long id){service.close(id);return ResponseEntity.ok(ApiResponse.ok("Đã đóng đợt thu."));}
    @GetMapping("/receivables") public ResponseEntity<?> receivables(@RequestParam(required=false)String keyword,@RequestParam(defaultValue="ALL")String status){return ResponseEntity.ok(ApiResponse.ok("Lấy công nợ thành công.",service.receivables(keyword,status)));}
    @PostMapping("/records/{id}/payments") public ResponseEntity<?> pay(@PathVariable long id,@RequestBody Map<String,Object> r,org.springframework.security.core.Authentication auth){return ResponseEntity.ok(ApiResponse.ok("Ghi nhận thanh toán thành công.",service.pay(id,r,auth.getName())));}
    @GetMapping("/payments") public ResponseEntity<?> payments(@RequestParam(required=false)String keyword,@RequestParam(required=false)String fromDate,@RequestParam(required=false)String toDate,@RequestParam(defaultValue="ALL")String paymentMethod,@RequestParam(required=false)Long campaignId,@RequestParam(required=false)Long householdId,@RequestParam(required=false)String apartmentCode){return ResponseEntity.ok(ApiResponse.ok("Lấy lịch sử thanh toán thành công.",service.paymentHistory(keyword,fromDate,toDate,paymentMethod,campaignId,householdId,apartmentCode)));}
    @GetMapping("/records/{id}/payments") public ResponseEntity<?> recordPayments(@PathVariable long id){return ResponseEntity.ok(ApiResponse.ok("Lấy lịch sử khoản phải thu thành công.",service.recordPayments(id)));}
    @GetMapping("/records/{id}/members") public ResponseEntity<?> paymentMembers(@PathVariable long id){return ResponseEntity.ok(ApiResponse.ok("Lấy thành viên nộp tiền thành công.",service.paymentMembers(id)));}
    @GetMapping(value="/payments/export",produces="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public ResponseEntity<byte[]> exportPayments(@RequestParam(required=false)String keyword,@RequestParam(required=false)String fromDate,@RequestParam(required=false)String toDate,@RequestParam(defaultValue="ALL")String paymentMethod,@RequestParam(required=false)Long campaignId,@RequestParam(required=false)Long householdId,@RequestParam(required=false)String apartmentCode) {
        byte[] file=service.exportPayments(keyword,fromDate,toDate,paymentMethod,campaignId,householdId,apartmentCode);
        HttpHeaders headers=new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("lich-su-giao-dich.xlsx").build());
        return ResponseEntity.ok().headers(headers).body(file);
    }
}