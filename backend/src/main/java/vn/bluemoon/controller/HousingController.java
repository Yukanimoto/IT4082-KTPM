package vn.bluemoon.controller;

import org.springframework.web.bind.annotation.*;
import vn.bluemoon.common.ApiResponse;
import vn.bluemoon.service.HousingService;
import java.util.Map;

@RestController
@RequestMapping("/api/housing")
public class HousingController {
    private final HousingService service;
    public HousingController(HousingService service) { this.service=service; }
    @GetMapping("/{resource}") public Object list(@PathVariable String resource) { return ApiResponse.ok("Tra cứu thành công.",service.list(resource)); }
    @GetMapping("/{resource}/{id}") public Object detail(@PathVariable String resource,@PathVariable long id) { return ApiResponse.ok("Chi tiết.",service.detail(resource,id)); }
    @PostMapping("/{resource}") public Object create(@PathVariable String resource,@RequestBody Map<String,Object> body) { return ApiResponse.ok("Đã ghi nhận.",service.save(resource,null,body)); }
    @PutMapping("/{resource}/{id}") public Object update(@PathVariable String resource,@PathVariable long id,@RequestBody Map<String,Object> body) { return ApiResponse.ok("Đã cập nhật.",service.save(resource,id,body)); }
    @DeleteMapping("/{resource}/{id}") public Object delete(@PathVariable String resource,@PathVariable long id) { service.delete(resource,id); return ApiResponse.ok("Đã xóa."); }
    @PutMapping("/households/{householdId}/owner/{residentId}") public Object changeOwner(@PathVariable long householdId,@PathVariable long residentId) { return ApiResponse.ok("Đã thay đổi chủ hộ.",service.changeOwner(householdId,residentId)); }
}