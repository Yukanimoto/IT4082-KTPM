package vn.bluemoon.security;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import vn.bluemoon.auth.entity.User;
import vn.bluemoon.auth.repository.UserRepository;

import java.util.List;

// load user cho Spring Security
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(@org.jspecify.annotations.NonNull String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản: " + username));

        return new TenantUserDetails(
                user.getUsername(),
                user.getPasswordHash(),
                user.getBuildingId(),
                user.isActive(),
                List.of(new SimpleGrantedAuthority("ROLE_" + ("ADMIN".equals(user.getRole()) ? "SUPER_ADMIN" : user.getRole())))
        );
    }
}