package vn.bluemoon.admin;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.bluemoon.common.ApiResponse;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminController {
    private final JdbcTemplate jdbc;
    public AdminController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/overview")
    public ApiResponse<?> overview() {
        return ApiResponse.ok("Lấy tổng quan hệ thống thành công.", Map.of(
                "buildings", count("buildings"), "managers", jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE role='BUILDING_MANAGER'", Long.class),
                "residents", count("residents"), "apartments", count("apartments"), "feeRecords", count("fee_records")));
    }
    @GetMapping("/buildings") public ApiResponse<?> buildings() { return ApiResponse.ok("Lấy danh sách chung cư thành công.", jdbc.queryForList("SELECT * FROM buildings ORDER BY id DESC")); }
    @PostMapping("/buildings") public ApiResponse<?> createBuilding(@RequestBody Map<String,Object> r) {
        String name = text(r,"name"), code = text(r,"code"), address = text(r,"address");
        if (name.isBlank() || code.isBlank() || address.isBlank()) throw new IllegalArgumentException("Tên, mã và địa chỉ chung cư là bắt buộc.");
        jdbc.update("INSERT INTO buildings(name,code,address,phone,email,status) VALUES(?,?,?,?,?,'ACTIVE')", name, code, address, r.get("phone"), r.get("email"));
        return ApiResponse.ok("Đã tạo chung cư.", jdbc.queryForMap("SELECT * FROM buildings WHERE id=LAST_INSERT_ID()"));
    }
    @PutMapping("/buildings/{id}/status") public ApiResponse<?> buildingStatus(@PathVariable long id, @RequestParam String value) {
        if (!value.equals("ACTIVE") && !value.equals("LOCKED")) throw new IllegalArgumentException("Trạng thái không hợp lệ.");
        jdbc.update("UPDATE buildings SET status=? WHERE id=?", value, id);
        if (value.equals("LOCKED")) jdbc.update("UPDATE users SET is_active=FALSE,status='LOCKED' WHERE building_id=?", id);
        return ApiResponse.ok("Đã cập nhật trạng thái chung cư.");
    }
    @GetMapping("/users") public ApiResponse<?> users() { return ApiResponse.ok("Lấy danh sách tài khoản thành công.", jdbc.queryForList("SELECT u.id,u.full_name,u.username,u.email,u.phone,u.role,u.is_active,u.status,u.building_id,b.name AS building_name,u.created_at FROM users u LEFT JOIN buildings b ON b.id=u.building_id ORDER BY u.id DESC")); }
    @PutMapping("/users/{id}/approve") public ApiResponse<?> approve(@PathVariable long id) {
        jdbc.update("UPDATE users u JOIN buildings b ON b.id=u.building_id SET u.is_active=TRUE,u.status='ACTIVE',b.status='ACTIVE' WHERE u.id=? AND u.role='BUILDING_MANAGER' AND u.status='PENDING'", id);
        return ApiResponse.ok("Đã duyệt tài khoản quản lý và chung cư.");
    }
    @PutMapping("/users/{id}/status") public ApiResponse<?> userStatus(@PathVariable long id, @RequestParam String value) {
        boolean active = "ACTIVE".equals(value); if (!active && !"LOCKED".equals(value)) throw new IllegalArgumentException("Trạng thái không hợp lệ.");
        jdbc.update("UPDATE users SET is_active=?,status=? WHERE id=? AND role='BUILDING_MANAGER'", active, value, id);
        return ApiResponse.ok("Đã cập nhật trạng thái tài khoản.");
    }
    private long count(String table) { return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Long.class); }
    private String text(Map<String,Object> r,String key) { return r.get(key)==null ? "" : r.get(key).toString().trim(); }
}