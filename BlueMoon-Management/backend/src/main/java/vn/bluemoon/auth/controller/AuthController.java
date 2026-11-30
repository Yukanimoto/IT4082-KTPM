package vn.bluemoon.auth.controller;
import java.security.Principal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.bluemoon.auth.dto.AuthDto.*;
import vn.bluemoon.auth.service.AuthService;
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService service;
    public AuthController(AuthService service) { this.service=service; }
    @PostMapping("/login") public Token login(@Valid @RequestBody Login data) { return service.login(data); }
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) public Profile register(@Valid @RequestBody Register data) { return service.register(data); }
    @GetMapping("/profile") public Profile profile(Principal user) { return service.profile(user.getName()); }
    @PutMapping("/profile") public Profile update(Principal user,@Valid @RequestBody ProfileUpdate data) { return service.update(user.getName(),data); }
    @PutMapping("/change-password") @ResponseStatus(HttpStatus.NO_CONTENT) public void change(Principal user,@Valid @RequestBody PasswordChange data) { service.change(user.getName(),data); }
}
