package vn.bluemoon.auth.service;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.bluemoon.auth.dto.AuthDto.*;
import vn.bluemoon.auth.entity.User;
import vn.bluemoon.auth.repository.UserRepository;
import vn.bluemoon.security.JwtTokenProvider;
@Service
public class AuthService {
    private final UserRepository repo;
    private final PasswordEncoder encoder;
    private final JwtTokenProvider tokens;
    public AuthService(UserRepository repo, PasswordEncoder encoder, JwtTokenProvider tokens) {
        this.repo=repo; this.encoder=encoder; this.tokens=tokens;
    }
    private User get(String username) { return repo.findByUsername(username).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy tài khoản")); }
    private Profile view(User user) { return new Profile(user.id,user.username,user.fullName,user.email,user.phone,user.role); }
    private void validatePassword(String value) {
        if (value.getBytes(StandardCharsets.UTF_8).length > 72) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Mật khẩu vượt quá 72 byte");
    }
    public Token login(Login data) {
        validatePassword(data.password());
        User user = repo.findByUsername(data.username()).orElse(null);
        if (user == null || !encoder.matches(data.password(),user.passwordHash)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sai tên đăng nhập hoặc mật khẩu");
        return new Token(tokens.create(user),view(user));
    }
    @Transactional public Profile register(Register data) {
        validatePassword(data.password());
        if (repo.existsByUsername(data.username())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Tên đăng nhập đã tồn tại");
        User user=new User(); user.username=data.username(); user.passwordHash=encoder.encode(data.password());
        user.fullName=data.fullName(); user.email=data.email(); user.phone=data.phone(); user.role="STAFF";
        return view(repo.save(user));
    }
    public Profile profile(String username) { return view(get(username)); }
    @Transactional public Profile update(String username, ProfileUpdate data) {
        User user=get(username); user.fullName=data.fullName(); user.email=data.email(); user.phone=data.phone();
        return view(repo.save(user));
    }
    @Transactional public void change(String username, PasswordChange data) {
        validatePassword(data.oldPassword()); validatePassword(data.newPassword());
        User user=get(username);
        if (!encoder.matches(data.oldPassword(),user.passwordHash)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Mật khẩu hiện tại không đúng");
        if (encoder.matches(data.newPassword(),user.passwordHash)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Mật khẩu mới phải khác mật khẩu cũ");
        user.passwordHash=encoder.encode(data.newPassword()); repo.save(user);
    }
}
