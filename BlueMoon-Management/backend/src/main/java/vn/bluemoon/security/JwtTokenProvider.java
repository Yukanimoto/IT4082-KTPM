package vn.bluemoon.security;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;
import vn.bluemoon.auth.entity.User;
@Component
public class JwtTokenProvider {
    private final JwtEncoder encoder;
    public JwtTokenProvider(JwtEncoder encoder) { this.encoder = encoder; }
    public String create(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("bluemoon").issuedAt(now)
            .expiresAt(now.plusSeconds(1800)).subject(user.username).claim("role", user.role).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
