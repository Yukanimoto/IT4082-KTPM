package vn.bluemoon.auth.service;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import vn.bluemoon.auth.entity.User;
import vn.bluemoon.auth.repository.UserRepository;
@Component
public class AdminInitializer implements CommandLineRunner {
    private final UserRepository repo;
    private final PasswordEncoder encoder;
    private final String password;
    public AdminInitializer(UserRepository repo,PasswordEncoder encoder,@Value("${app.admin-password}") String password) {
        this.repo=repo; this.encoder=encoder; this.password=password;
    }
    public void run(String... args) {
        if (repo.existsByUsername("admin")) return;
        if (password.length()<12 || password.getBytes(StandardCharsets.UTF_8).length>72) throw new IllegalStateException("Đặt ADMIN_PASSWORD (ít nhất 12 ký tự, tối đa 72 byte) để tạo tài khoản quản trị lần đầu");
        User admin=new User(); admin.username="admin"; admin.passwordHash=encoder.encode(password);
        admin.fullName="Quản trị viên"; admin.email="admin@example.invalid"; admin.role="ADMIN";
        repo.save(admin);
    }
}
