package com.example.ecomerce.service;

import com.example.ecomerce.dto.AuthResponse;
import com.example.ecomerce.dto.LoginDTO;
import com.example.ecomerce.dto.MeResponse;
import com.example.ecomerce.dto.UserDTO;
import com.example.ecomerce.model.User;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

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
        when(passwordEncoder.encode("plain-password")).thenReturn("hashed-password");
        when(jwtService.generateToken(org.mockito.ArgumentMatchers.any(User.class))).thenReturn("signed-token");
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        AuthResponse response = authService.register(dto);

        assertEquals(new AuthResponse("signed-token"), response);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertEquals("alice", savedUser.getUsername());
        assertEquals("alice@example.com", savedUser.getEmail());
        assertEquals("hashed-password", savedUser.getPassword());
        assertEquals("USER", savedUser.getRole());
        assertNotNull(savedUser.getDate());
        verify(jwtService).generateToken(savedUser);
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

        assertEquals(new AuthResponse("signed-token"), authService.login(dto));
        verify(jwtService).generateToken(user);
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
}
