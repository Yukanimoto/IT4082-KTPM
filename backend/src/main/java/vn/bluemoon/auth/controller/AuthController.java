package vn.bluemoon.auth.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import vn.bluemoon.auth.dto.*;
import vn.bluemoon.auth.service.AuthService;
import vn.bluemoon.common.ApiResponse;

// API quan ly tai khoan
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Void>> register(@RequestBody RegisterRequest req) {
        authService.register(req);
        return ResponseEntity.ok(ApiResponse.ok("Đăng ký tài khoản thành công."));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@RequestBody LoginRequest req) {
        AuthResponse data = authService.login(req);
        return ResponseEntity.ok(ApiResponse.ok("Đăng nhập thành công.", data));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        authService.logout(authHeader);
        return ResponseEntity.ok(ApiResponse.ok("Đăng xuất thành công."));
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<UserResponse>> getProfile(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("Lấy thông tin thành công.", authService.getProfile(auth.getName())));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(Authentication auth,
                                                                   @RequestBody UpdateProfileRequest req) {
        UserResponse updated = authService.updateProfile(auth.getName(), req);
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật thông tin cá nhân thành công.", updated));
    }

    @PutMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(Authentication auth,
                                                            @RequestHeader("Authorization") String header,
                                                            @RequestBody ChangePasswordRequest req) {
        authService.changePassword(auth.getName(), req, header);
        return ResponseEntity.ok(ApiResponse.ok("Đổi mật khẩu thành công."));
    }

    @DeleteMapping("/account")
    public ResponseEntity<ApiResponse<Void>> deleteAccount(Authentication auth,
                                                           @RequestHeader("Authorization") String header,
                                                           @RequestBody DeleteAccountRequest req) {
        authService.deleteAccount(auth.getName(), req, header);
        return ResponseEntity.ok(ApiResponse.ok("Tài khoản đã được xóa. Các dữ liệu nghiệp vụ được lưu giữ."));
    }
}