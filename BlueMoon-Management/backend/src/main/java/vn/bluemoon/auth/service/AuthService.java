package vn.bluemoon.auth.service;

import io.jsonwebtoken.Claims;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import vn.bluemoon.auth.dto.*;
import vn.bluemoon.auth.entity.InvalidatedToken;
import vn.bluemoon.auth.entity.User;
import vn.bluemoon.auth.repository.InvalidatedTokenRepository;
import vn.bluemoon.auth.repository.UserRepository;
import vn.bluemoon.exception.BusinessException;
import vn.bluemoon.exception.ResourceNotFoundException;
import vn.bluemoon.security.JwtTokenProvider;

import java.time.ZoneId;
import java.util.regex.Pattern;

// xu ly nghiep vu tai khoan (UC01 - UC05)
@Service
public class AuthService {

    private final UserRepository userRepo;
    private final InvalidatedTokenRepository invalidatedTokenRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    private static final Pattern EMAIL_REGEX =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_REGEX =
            Pattern.compile("^(0|\\+84)[0-9]{9}$");
    private static final Pattern PASSWORD_REGEX =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$");

    public AuthService(UserRepository userRepo,
                       InvalidatedTokenRepository invalidatedTokenRepo,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider) {
        this.userRepo = userRepo;
        this.invalidatedTokenRepo = invalidatedTokenRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    // UC01: dang ky
    public void register(RegisterRequest req) {
        if (isBlank(req.getFullName()) || isBlank(req.getUsername()) || isBlank(req.getEmail())
                || isBlank(req.getPassword()) || isBlank(req.getConfirmPassword())) {
            throw new BusinessException("Cần nhập đầy đủ các trường thông tin bắt buộc.");
        }
        if (!EMAIL_REGEX.matcher(req.getEmail().trim()).matches()) {
            throw new BusinessException("Định dạng email không hợp lệ.");
        }
        if (userRepo.existsByUsername(req.getUsername().trim()) || userRepo.existsByEmail(req.getEmail().trim())) {
            throw new BusinessException("Tên đăng nhập hoặc email đã tồn tại trong hệ thống.");
        }
        if (!req.getPassword().equals(req.getConfirmPassword())) {
            throw new BusinessException("Mật khẩu xác nhận không khớp với mật khẩu đã nhập.");
        }
        if (!PASSWORD_REGEX.matcher(req.getPassword()).matches()) {
            throw new BusinessException("Mật khẩu phải tối thiểu 8 ký tự, gồm chữ hoa, chữ thường và số.");
        }

        User user = new User();
        user.setFullName(req.getFullName().trim());
        user.setUsername(req.getUsername().trim());
        user.setEmail(req.getEmail().trim());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        userRepo.save(user);
    }

    // UC02: dang nhap
    public AuthResponse login(LoginRequest req) {
        if (isBlank(req.getUsername()) || isBlank(req.getPassword())) {
            throw new BusinessException("Cần nhập đầy đủ tên đăng nhập và mật khẩu.");
        }

        User user = userRepo.findByUsername(req.getUsername().trim())
                .orElseThrow(() -> new BusinessException("Tên đăng nhập hoặc mật khẩu không chính xác.", HttpStatus.UNAUTHORIZED));

        if (!user.isActive() || !passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new BusinessException("Tên đăng nhập hoặc mật khẩu không chính xác.", HttpStatus.UNAUTHORIZED);
        }

        String token = jwtTokenProvider.generateToken(user.getUsername());
        return new AuthResponse(token, UserResponse.from(user));
    }

    // UC03: dang xuat
    public void logout(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new BusinessException("Phiên đăng nhập đã hết hạn hoặc không còn hợp lệ.", HttpStatus.UNAUTHORIZED);
        }
        String token = authHeader.substring(7);
        if (!jwtTokenProvider.validateToken(token)) {
            throw new BusinessException("Phiên đăng nhập đã hết hạn hoặc không còn hợp lệ.", HttpStatus.UNAUTHORIZED);
        }

        Claims claims = jwtTokenProvider.parseClaims(token);
        String tokenId = claims.getId();
        if (invalidatedTokenRepo.existsById(tokenId)) {
            throw new BusinessException("Phiên đăng nhập đã hết hạn hoặc không còn hợp lệ.", HttpStatus.UNAUTHORIZED);
        }

        User user = getByUsername(claims.getSubject());
        var expiresAt = claims.getExpiration().toInstant()
                .atZone(ZoneId.systemDefault()).toLocalDateTime();
        invalidatedTokenRepo.save(new InvalidatedToken(tokenId, user.getId(), expiresAt));
    }

    // UC04: xem thong tin ca nhan
    public UserResponse getProfile(String username) {
        return UserResponse.from(getByUsername(username));
    }

    // UC04: cap nhat thong tin ca nhan
    public UserResponse updateProfile(String username, UpdateProfileRequest req) {
        if (isBlank(req.getFullName()) || isBlank(req.getEmail())) {
            throw new BusinessException("Các trường thông tin bắt buộc không được để trống.");
        }
        if (!EMAIL_REGEX.matcher(req.getEmail().trim()).matches()) {
            throw new BusinessException("Định dạng email hoặc số điện thoại không hợp lệ.");
        }
        if (!isBlank(req.getPhone()) && !PHONE_REGEX.matcher(req.getPhone().trim()).matches()) {
            throw new BusinessException("Định dạng email hoặc số điện thoại không hợp lệ.");
        }

        User user = getByUsername(username);
        if (!user.getEmail().equalsIgnoreCase(req.getEmail().trim()) && userRepo.existsByEmail(req.getEmail().trim())) {
            throw new BusinessException("Email đã tồn tại trong hệ thống.");
        }

        user.setFullName(req.getFullName().trim());
        user.setEmail(req.getEmail().trim());
        user.setPhone(isBlank(req.getPhone()) ? null : req.getPhone().trim());
        return UserResponse.from(userRepo.save(user));
    }

    // UC05: doi mat khau
    public void changePassword(String username, ChangePasswordRequest req) {
        if (isBlank(req.getCurrentPassword()) || isBlank(req.getNewPassword()) || isBlank(req.getConfirmNewPassword())) {
            throw new BusinessException("Cần nhập đầy đủ các trường thông tin bắt buộc.");
        }

        User user = getByUsername(username);
        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Mật khẩu hiện tại không chính xác.");
        }
        if (!req.getNewPassword().equals(req.getConfirmNewPassword())) {
            throw new BusinessException("Mật khẩu mới và mật khẩu xác nhận không trùng khớp.");
        }
        if (!PASSWORD_REGEX.matcher(req.getNewPassword()).matches()) {
            throw new BusinessException("Mật khẩu mới không đáp ứng yêu cầu bảo mật.");
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepo.save(user);
    }

    private User getByUsername(String username) {
        return userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản."));
    }
}