package vn.bluemoon.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import vn.bluemoon.auth.dto.DeleteAccountRequest;
import vn.bluemoon.auth.dto.LoginRequest;
import vn.bluemoon.auth.dto.RegisterRequest;
import vn.bluemoon.auth.entity.InvalidatedToken;
import vn.bluemoon.auth.entity.User;
import vn.bluemoon.auth.repository.InvalidatedTokenRepository;
import vn.bluemoon.auth.repository.UserRepository;
import vn.bluemoon.auth.service.AuthService;
import vn.bluemoon.building.entity.Building;
import vn.bluemoon.building.repository.BuildingRepository;
import vn.bluemoon.exception.BusinessException;
import vn.bluemoon.security.JwtTokenProvider;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private UserRepository users;
    private InvalidatedTokenRepository invalidated;
    private PasswordEncoder encoder;
    private JwtTokenProvider jwt;
    private BuildingRepository buildings;
    private AuthService service;

    @BeforeEach void setup() {
        users = mock(UserRepository.class);
        invalidated = mock(InvalidatedTokenRepository.class);
        encoder = mock(PasswordEncoder.class);
        jwt = mock(JwtTokenProvider.class);
        buildings = mock(BuildingRepository.class);
        service = new AuthService(users, invalidated, encoder, jwt, buildings);
    }

    @Test void registerCreatesActiveBuildingManagerAndStoresPhone() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Manager"); req.setUsername("manager"); req.setEmail("manager@example.com");
        req.setPhone("0912345678"); req.setPassword("Secure123"); req.setConfirmPassword("Secure123");
        req.setBuildingName("Building"); req.setBuildingCode("BLD-1"); req.setBuildingAddress("Address");
        when(encoder.encode("Secure123")).thenReturn("encoded");
        when(buildings.save(any(Building.class))).thenAnswer(invocation -> {
            Building b = invocation.getArgument(0);
            ReflectionTestUtils.setField(b, "id", 9L);
            return b;
        });
        service.register(req);
        verify(buildings).save(argThat(b -> "ACTIVE".equals(b.getStatus())));
        verify(users).save(argThat(u -> u.isActive() && "ACTIVE".equals(u.getStatus())
                && "0912345678".equals(u.getPhone()) && "encoded".equals(u.getPasswordHash())));
    }

    @Test void deletionRequiresMatchingUsernameAndPassword() {
        User user = new User(); user.setId(5L); user.setUsername("manager"); user.setPasswordHash("encoded");
        when(users.findByUsername("manager")).thenReturn(Optional.of(user));
        when(encoder.matches("bad", "encoded")).thenReturn(false);
        DeleteAccountRequest req = new DeleteAccountRequest(); req.setCurrentPassword("bad"); req.setConfirmUsername("manager");
        assertThrows(BusinessException.class, () -> service.deleteAccount("manager", req, "Bearer token"));
        verify(users, never()).save(any(User.class));
    }

    @Test void loginActivatesLegacyPendingRegistrationAndBuildingWithoutAdminApproval() {
        User user = new User(); user.setId(6L); user.setUsername("legacy"); user.setPasswordHash("encoded");
        user.setActive(false); user.setStatus("PENDING"); user.setBuildingId(10L);
        Building building = new Building(); building.setStatus("PENDING");
        LoginRequest req = new LoginRequest(); req.setUsername("legacy"); req.setPassword("Secure123");
        when(users.findByUsername("legacy")).thenReturn(Optional.of(user));
        when(buildings.findById(10L)).thenReturn(Optional.of(building));
        when(encoder.matches("Secure123", "encoded")).thenReturn(true);
        when(jwt.generateToken("legacy")).thenReturn("jwt");

        assertNotNull(service.login(req));
        assertTrue(user.isActive()); assertEquals("ACTIVE", user.getStatus());
        assertEquals("ACTIVE", building.getStatus());
        verify(users).save(user); verify(buildings).save(building);
    }

    @Test void deletionAnonymizesDisablesAndRevokesCurrentSessionWithoutRemovingBusinessReferences() {
        User user = new User(); user.setId(5L); user.setUsername("manager"); user.setEmail("manager@example.com"); user.setPhone("0912345678"); user.setPasswordHash("encoded");
        when(users.findByUsername("manager")).thenReturn(Optional.of(user));
        when(encoder.matches("Secure123", "encoded")).thenReturn(true);
        when(encoder.encode(anyString())).thenReturn("randomized");
        when(jwt.validateToken("token")).thenReturn(true);
        when(jwt.parseClaims("token")).thenReturn(io.jsonwebtoken.Jwts.claims().id("jti").subject("manager")
                .expiration(new java.util.Date(System.currentTimeMillis() + 60_000)).build());
        when(invalidated.existsById("jti")).thenReturn(false);
        DeleteAccountRequest req = new DeleteAccountRequest(); req.setCurrentPassword("Secure123"); req.setConfirmUsername("manager");
        service.deleteAccount("manager", req, "Bearer token");
        assertFalse(user.isActive()); assertEquals("DELETED", user.getStatus());
        assertEquals("deleted_5", user.getUsername()); assertEquals("deleted_5@invalid.local", user.getEmail());
        verify(users).save(user);
        verify(invalidated).save(any(InvalidatedToken.class));
    }
}