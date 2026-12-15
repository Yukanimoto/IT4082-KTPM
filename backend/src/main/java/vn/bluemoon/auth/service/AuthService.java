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
    @org.springframework.transaction.annotation.Transactional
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
        if (!isBlank(req.getPhone()) && !PHONE_REGEX.matcher(req.getPhone().trim()).matches()) {
            throw new BusinessException("Định dạng số điện thoại không hợp lệ.");
        }
        Building building = new Building();
        building.setName(req.getBuildingName().trim());
        building.setCode(isBlank(req.getBuildingCode()) ? "BLD-" + System.currentTimeMillis() : req.getBuildingCode().trim());
        if (buildingRepo.existsByCodeIgnoreCase(building.getCode())) throw new BusinessException("Mã chung cư đã tồn tại.");
        building.setAddress(req.getBuildingAddress().trim());
        building.setPhone(isBlank(req.getBuildingPhone()) ? null : req.getBuildingPhone().trim());
        building.setEmail(isBlank(req.getBuildingEmail()) ? null : req.getBuildingEmail().trim());
        building.setStatus("ACTIVE");
        building = buildingRepo.save(building);

        User user = new User();
        user.setFullName(req.getFullName().trim());
        user.setUsername(req.getUsername().trim());
        user.setEmail(req.getEmail().trim());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRole("BUILDING_MANAGER");
        user.setBuildingId(building.getId());
        user.setPhone(isBlank(req.getPhone()) ? null : req.getPhone().trim());
        user.setActive(true);
        user.setStatus("ACTIVE");
        userRepo.save(user);
    }

    // UC02: dang nhap
    @org.springframework.transaction.annotation.Transactional
    public AuthResponse login(LoginRequest req) {
        if (isBlank(req.getUsername()) || isBlank(req.getPassword())) {
            throw new BusinessException("Cần nhập đầy đủ tên đăng nhập và mật khẩu.");
        }

        User user = userRepo.findByUsername(req.getUsername().trim())
                .orElseThrow(() -> new BusinessException("Tên đăng nhập hoặc mật khẩu không chính xác.", HttpStatus.UNAUTHORIZED));

        // Backfill registrations created before approval was removed. Explicitly locked
        // accounts remain blocked; pending registrations are activated on first login.
        if (!user.isActive() || !"ACTIVE".equals(user.getStatus())) {
            if ("PENDING".equals(user.getStatus())) {
                user.setActive(true);
                user.setStatus("ACTIVE");
                userRepo.save(user);
            } else {
                throw new BusinessException("Tài khoản đã bị khóa hoặc vô hiệu hóa.", HttpStatus.FORBIDDEN);
            }
        }
        if (user.getBuildingId() != null) {
            Building building = buildingRepo.findById(user.getBuildingId()).orElseThrow(() -> new BusinessException("Chung cư không tồn tại.", HttpStatus.FORBIDDEN));
            if ("PENDING".equals(building.getStatus())) {
                building.setStatus("ACTIVE");
                buildingRepo.save(building);
            } else if (!"ACTIVE".equals(building.getStatus())) {
                throw new BusinessException("Chung cư đang bị khóa.", HttpStatus.FORBIDDEN);
            }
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
        if (isBlank(header) || !header.startsWith("Bearer ")) {
            throw new BusinessException("Phiên đăng nhập đã hết hạn hoặc không còn hợp lệ.", HttpStatus.UNAUTHORIZED);
        }
        String currentToken = header.substring(7);
        if (!jwtTokenProvider.validateToken(currentToken)) {
            throw new BusinessException("Phiên đăng nhập đã hết hạn hoặc không còn hợp lệ.", HttpStatus.UNAUTHORIZED);
        }
        String currentTokenId = jwtTokenProvider.parseClaims(currentToken).getId();
        if (invalidatedTokenRepo.existsById(currentTokenId)) {
            throw new BusinessException("Phiên đăng nhập đã hết hạn hoặc không còn hợp lệ.", HttpStatus.UNAUTHORIZED);
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepo.save(user);
        var claims = jwtTokenProvider.parseClaims(currentToken);
        var expiresAt = claims.getExpiration().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        invalidatedTokenRepo.save(new InvalidatedToken(currentTokenId, user.getId(), expiresAt));
    }

    @org.springframework.transaction.annotation.Transactional
    public void deleteAccount(String username, DeleteAccountRequest req, String header) {
        if (req == null || isBlank(req.getCurrentPassword()) || isBlank(req.getConfirmUsername())) {
            throw new BusinessException("Cần nhập mật khẩu hiện tại và tên đăng nhập để xác nhận.");
        }
        User user = getByUsername(username);
        if (!user.getUsername().equals(req.getConfirmUsername().trim())) {
            throw new BusinessException("Tên đăng nhập xác nhận không chính xác.");
        }
        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Mật khẩu hiện tại không chính xác.");
        }
        if ("ADMIN".equals(user.getRole()) || "SUPER_ADMIN".equals(user.getRole())) {
            throw new BusinessException("Không thể xóa tài khoản quản trị hệ thống.");
        }
        if (isBlank(header) || !header.startsWith("Bearer ")) {
            throw new BusinessException("Phiên đăng nhập đã hết hạn hoặc không còn hợp lệ.", HttpStatus.UNAUTHORIZED);
        }
        String currentToken = header.substring(7);
        if (!jwtTokenProvider.validateToken(currentToken)) {
            throw new BusinessException("Phiên đăng nhập đã hết hạn hoặc không còn hợp lệ.", HttpStatus.UNAUTHORIZED);
        }
        Claims claims = jwtTokenProvider.parseClaims(currentToken);
        String currentTokenId = claims.getId();
        if (invalidatedTokenRepo.existsById(currentTokenId)) {
            throw new BusinessException("Phiên đăng nhập đã hết hạn hoặc không còn hợp lệ.", HttpStatus.UNAUTHORIZED);
        }
        var expiresAt = claims.getExpiration().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        invalidatedTokenRepo.save(new InvalidatedToken(currentTokenId, user.getId(), expiresAt));
        // Keep financial records and their creator references intact; disable the account and
        // replace its credentials instead of deleting referenced user/building records.
        user.setActive(false);
        user.setStatus("DELETED");
        user.setUsername("deleted_" + user.getId());
        user.setEmail("deleted_" + user.getId() + "@invalid.local");
        user.setPhone(null);
        user.setPasswordHash(passwordEncoder.encode(java.util.UUID.randomUUID().toString()));
        userRepo.save(user);
    }

    private User getByUsername(String username) {
        return userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản."));
    }
}