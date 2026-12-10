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
import vn.bluemoon.building.entity.Building;
import vn.bluemoon.building.repository.BuildingRepository;

import java.time.ZoneId;
import java.util.regex.Pattern;

// xu ly nghiep vu tai khoan (UC01 - UC05)
@Service
public class AuthService {

    private final UserRepository userRepo;
    private final InvalidatedTokenRepository invalidatedTokenRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final BuildingRepository buildingRepo;

    private static final Pattern EMAIL_REGEX =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_REGEX =
            Pattern.compile("^(0|\\+84)[0-9]{9}$");
    private static final Pattern PASSWORD_REGEX =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$");

    public AuthService(UserRepository userRepo,
                       InvalidatedTokenRepository invalidatedTokenRepo,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       BuildingRepository buildingRepo) {
        this.userRepo = userRepo;
        this.invalidatedTokenRepo = invalidatedTokenRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.buildingRepo = buildingRepo;
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    // UC01: dang ky
    public void register(RegisterRequest req) {
        if (isBlank(req.getFullName()) || isBlank(req.getUsername()) || isBlank(req.getEmail())
                || isBlank(req.getPassword()) || isBlank(req.getConfirmPassword())
                || isBlank(req.getBuildingName()) || isBlank(req.getBuildingAddress())) {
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

        if (buildingRepo.existsByNameIgnoreCase(req.getBuildingName().trim())) {
            throw new BusinessException("Tên chung cư đã tồn tại.");
        }
        Building building = new Building();
        building.setName(req.getBuildingName().trim());
        building.setCode(isBlank(req.getBuildingCode()) ? "BLD-" + System.currentTimeMillis() : req.getBuildingCode().trim());
        if (buildingRepo.existsByCodeIgnoreCase(building.getCode())) throw new BusinessException("Mã chung cư đã tồn tại.");
        building.setAddress(req.getBuildingAddress().trim());
        building.setPhone(isBlank(req.getBuildingPhone()) ? null : req.getBuildingPhone().trim());
        building.setEmail(isBlank(req.getBuildingEmail()) ? null : req.getBuildingEmail().trim());
        building.setStatus("PENDING");
        building = buildingRepo.save(building);

        User user = new User();
        user.setFullName(req.getFullName().trim());
        user.setUsername(req.getUsername().trim());
        user.setEmail(req.getEmail().trim());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRole("BUILDING_MANAGER");
        user.setBuildingId(building.getId());
        user.setActive(false);
        user.setStatus("PENDING");
        userRepo.save(user);
    }

    // UC02: dang nhap
    public AuthResponse login(LoginRequest req) {
        if (isBlank(req.getUsername()) || isBlank(req.getPassword())) {
            throw new BusinessException("Cần nhập đầy đủ tên đăng nhập và mật khẩu.");
        }

        User user = userRepo.findByUsername(req.getUsername().trim())
                .orElseThrow(() -> new BusinessException("Tên đăng nhập hoặc mật khẩu không chính xác.", HttpStatus.UNAUTHORIZED));

        if (!user.isActive() || !"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException("Tài khoản đang chờ Admin tổng duyệt hoặc đã bị khóa.", HttpStatus.FORBIDDEN);
        }
        if (user.getBuildingId() != null) {
            Building building = buildingRepo.findById(user.getBuildingId()).orElseThrow(() -> new BusinessException("Chung cư không tồn tại.", HttpStatus.FORBIDDEN));
            if (!"ACTIVE".equals(building.getStatus())) throw new BusinessException("Chung cư đang bị khóa hoặc chờ duyệt.", HttpStatus.FORBIDDEN);
        }
        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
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
    @org.springframework.transaction.annotation.Transactional
    public void changePassword(String username, ChangePasswordRequest req, String header) {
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
        logout(header);
    }

    private User getByUsername(String username) {
        return userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản."));
    }
}