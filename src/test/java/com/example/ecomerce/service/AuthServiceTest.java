package com.example.ecomerce.service;

import com.example.ecomerce.dto.AuthResponse;
import com.example.ecomerce.dto.LoginDTO;
import com.example.ecomerce.dto.MeResponse;
import com.example.ecomerce.dto.UserDTO;
import com.example.ecomerce.model.RefreshToken;
import com.example.ecomerce.model.User;
import com.example.ecomerce.repository.RefreshTokenRepository;
import com.example.ecomerce.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerSavesHashedPasswordAndReturnsToken() {
        UserDTO dto = new UserDTO("alice@example.com", "plain-password", "alice");
        when(userRepository.findUserByUsername("alice")).thenReturn(null);
        when(userRepository.save(org.mockito.ArgumentMatchers.any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(passwordEncoder.encode("plain-password")).thenReturn("hashed-password");
        when(jwtService.generateToken(org.mockito.ArgumentMatchers.any(User.class))).thenReturn("signed-token");
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        AuthResponse response = authService.register(dto);

        assertEquals("signed-token", response.token());
        assertNotNull(response.refreshToken());
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertEquals("alice", savedUser.getUsername());
        assertEquals("alice@example.com", savedUser.getEmail());
        assertEquals("hashed-password", savedUser.getPassword());
        assertEquals("USER", savedUser.getRole());
        assertNotNull(savedUser.getDate());
        verify(jwtService).generateToken(savedUser);
        verify(refreshTokenRepository).save(org.mockito.ArgumentMatchers.any(RefreshToken.class));
    }

    @Test
    void registerRejectsAnExistingUsername() {
        when(userRepository.findUserByUsername("alice")).thenReturn(user("alice", "encoded"));

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, () -> authService.register(
                        new UserDTO("alice@example.com", "password", "alice")));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(userRepository, never()).save(org.mockito.ArgumentMatchers.any(User.class));
        verify(passwordEncoder, never()).encode(org.mockito.ArgumentMatchers.anyString());
        verify(jwtService, never()).generateToken(org.mockito.ArgumentMatchers.any(User.class));
    }

    @Test
    void loginReturnsTokenWhenCredentialsAreValid() {
        User user = user("alice", "encoded-password");
        LoginDTO dto = loginDto("alice", "plain-password");
        when(userRepository.findUserByUsername("alice")).thenReturn(user);
        when(passwordEncoder.matches("plain-password", "encoded-password")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("signed-token");

        AuthResponse response = authService.login(dto);
        assertEquals("signed-token", response.token());
        assertNotNull(response.refreshToken());
        verify(jwtService).generateToken(user);
        ArgumentCaptor<RefreshToken> tokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(tokenCaptor.capture());
        assertNotEquals(response.refreshToken(), tokenCaptor.getValue().getTokenHash());
        assertEquals(64, tokenCaptor.getValue().getTokenHash().length());
        assertTrue(tokenCaptor.getValue().getExpiresAt().isAfter(LocalDateTime.now().plusDays(29)));
    }

    @Test
    void loginRejectsInvalidCredentials() {
        User user = user("alice", "encoded-password");
        when(userRepository.findUserByUsername("alice")).thenReturn(user);
        when(passwordEncoder.matches("wrong-password", "encoded-password")).thenReturn(false);

        ResponseStatusException wrongPasswordException = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(loginDto("alice", "wrong-password")));

        assertEquals(HttpStatus.UNAUTHORIZED, wrongPasswordException.getStatusCode());
        verify(jwtService, never()).generateToken(org.mockito.ArgumentMatchers.any(User.class));

        when(userRepository.findUserByUsername("missing")).thenReturn(null);

        ResponseStatusException unknownUserException = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(loginDto("missing", "password")));

        assertEquals(HttpStatus.UNAUTHORIZED, unknownUserException.getStatusCode());
        verify(passwordEncoder).matches("wrong-password", "encoded-password");
    }

    @Test
    void meReturnsPublicProfileWithoutPassword() {
        User user = user("alice", "encoded-password");
        user.setId(42L);
        user.setEmail("alice@example.com");
        user.setRole("USER");
        when(userRepository.findUserByUsername("alice")).thenReturn(user);

        assertEquals(new MeResponse(42L, "alice", "alice@example.com", "USER"), authService.me("alice"));
    }

    @Test
    void meReturnsNotFoundForAnUnknownUsername() {
        when(userRepository.findUserByUsername("missing")).thenReturn(null);

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, () -> authService.me("missing"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void refreshRevokesTheOldTokenAndIssuesAReplacement() {
        User user = user("alice", "encoded-password");
        RefreshToken current = refreshToken(user, false, LocalDateTime.now().plusDays(1));
        when(refreshTokenRepository.findByTokenHashForUpdate(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Optional.of(current));
        when(jwtService.generateToken(user)).thenReturn("rotated-access");

        AuthResponse response = authService.refresh("old-refresh-token");

        assertEquals("rotated-access", response.token());
        assertNotNull(response.refreshToken());
        assertNotEquals("old-refresh-token", response.refreshToken());
        assertTrue(current.isRevoked());
        ArgumentCaptor<RefreshToken> tokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository, org.mockito.Mockito.times(2)).save(tokenCaptor.capture());
        RefreshToken replacement = tokenCaptor.getAllValues().get(1);
        assertEquals(user, replacement.getUser());
        assertNotEquals(response.refreshToken(), replacement.getTokenHash());
    }

    @Test
    void refreshRejectsAnOldTokenAfterItHasBeenRotated() {
        User user = user("alice", "encoded");
        RefreshToken oldToken = refreshToken(user, false, LocalDateTime.now().plusDays(1));
        when(refreshTokenRepository.findByTokenHashForUpdate(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Optional.of(oldToken));
        when(jwtService.generateToken(user)).thenReturn("rotated-access");

        AuthResponse replacement = authService.refresh("replay-this-old-token");
        assertNotNull(replacement.refreshToken());

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class,
                        () -> authService.refresh("replay-this-old-token"));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        assertTrue(oldToken.isRevoked());
        verify(refreshTokenRepository, org.mockito.Mockito.times(2))
                .save(org.mockito.ArgumentMatchers.any(RefreshToken.class));
        verify(jwtService).generateToken(user);
    }

    @Test
    void refreshRejectsMissingTokenWithoutLookingItUp() {
        ResponseStatusException nullToken =
                assertThrows(ResponseStatusException.class, () -> authService.refresh(null));
        ResponseStatusException blankToken =
                assertThrows(ResponseStatusException.class, () -> authService.refresh("  "));

        assertEquals(HttpStatus.UNAUTHORIZED, nullToken.getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, blankToken.getStatusCode());
        verify(refreshTokenRepository, never())
                .findByTokenHashForUpdate(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void refreshRejectsAnUnknownToken() {
        when(refreshTokenRepository.findByTokenHashForUpdate(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, () -> authService.refresh("unknown-token"));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verify(refreshTokenRepository, never()).save(org.mockito.ArgumentMatchers.any(RefreshToken.class));
    }

    @Test
    void refreshRejectsAnExpiredToken() {
        RefreshToken expired = refreshToken(user("alice", "encoded"), false, LocalDateTime.now().minusSeconds(1));
        when(refreshTokenRepository.findByTokenHashForUpdate(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Optional.of(expired));

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, () -> authService.refresh("expired-token"));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verify(refreshTokenRepository, never()).save(org.mockito.ArgumentMatchers.any(RefreshToken.class));
    }

    @Test
    void logoutRevokesTheRefreshToken() {
        RefreshToken token = refreshToken(user("alice", "encoded"), false, LocalDateTime.now().plusDays(1));
        when(refreshTokenRepository.findByTokenHashForUpdate(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Optional.of(token));

        authService.logout("logout-token");

        assertTrue(token.isRevoked());
        verify(refreshTokenRepository).save(token);
    }

    @Test
    void logoutWithBlankTokenDoesNotQueryTheRepository() {
        authService.logout(" ");

        verify(refreshTokenRepository, never())
                .findByTokenHashForUpdate(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void logoutOfAnUnknownTokenIsIdempotent() {
        when(refreshTokenRepository.findByTokenHashForUpdate(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Optional.empty());

        authService.logout("unknown-token");

        verify(refreshTokenRepository, never()).save(org.mockito.ArgumentMatchers.any(RefreshToken.class));
    }

    @Test
    void logoutDoesNotSaveAnAlreadyRevokedTokenAgain() {
        RefreshToken token = refreshToken(user("alice", "encoded"), true, LocalDateTime.now().plusDays(1));
        when(refreshTokenRepository.findByTokenHashForUpdate(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Optional.of(token));

        authService.logout("already-revoked-token");

        verify(refreshTokenRepository, never()).save(org.mockito.ArgumentMatchers.any(RefreshToken.class));
    }

    private User user(String username, String password) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        return user;
    }

    private LoginDTO loginDto(String username, String password) {
        LoginDTO dto = new LoginDTO();
        dto.setUsername(username);
        dto.setPassword(password);
        return dto;
    }

    private RefreshToken refreshToken(User user, boolean revoked, LocalDateTime expiresAt) {
        RefreshToken token = new RefreshToken();
        token.setTokenHash("stored-hash");
        token.setUser(user);
        token.setRevoked(revoked);
        token.setExpiresAt(expiresAt);
        return token;
    }
}
