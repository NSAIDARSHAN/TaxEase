package com.taxease;

import com.taxease.dto.request.LoginRequest;
import com.taxease.dto.request.RegisterRequest;
import com.taxease.dto.response.AuthResponse;
import com.taxease.entity.Role;
import com.taxease.entity.User;
import com.taxease.entity.UserRole;
import com.taxease.entity.enums.RoleType;
import com.taxease.exception.AccountSuspendedException;
import com.taxease.exception.InvalidCredentialsException;
import com.taxease.exception.UserAlreadyExistsException;
import com.taxease.repository.*;
import com.taxease.security.JwtTokenProvider;
import com.taxease.security.UserPrincipal;
import com.taxease.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @Mock
    private UserProfileRepository userProfileRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider tokenProvider;

    @InjectMocks
    private AuthServiceImpl authService;

    private User sampleUser;
    private Role userRole;

    @BeforeEach
    void setUp() {
        userRole = Role.builder()
                .id(1L)
                .name(RoleType.ROLE_USER)
                .description("User Role")
                .build();

        sampleUser = User.builder()
                .id(100L)
                .uuid("test-uuid-100")
                .email("user@taxease.com")
                .passwordHash("$2a$12$hashedPassword")
                .fullName("Test Taxpayer")
                .isActive(true)
                .isVerified(false)
                .build();

        UserRole mapping = UserRole.builder()
                .user(sampleUser)
                .role(userRole)
                .build();
        sampleUser.getUserRoles().add(mapping);
    }

    @Test
    @DisplayName("Should successfully register a new user and return JWT token")
    void testRegisterSuccess() {
        RegisterRequest request = RegisterRequest.builder()
                .email("newuser@taxease.com")
                .password("Password@123")
                .fullName("New User")
                .build();

        when(userRepository.existsByEmail("newuser@taxease.com")).thenReturn(false);
        when(roleRepository.findByName(RoleType.ROLE_USER)).thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode("Password@123")).thenReturn("$2a$12$encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);
        when(tokenProvider.getExpirationMs()).thenReturn(86400000L);
        when(tokenProvider.generateTokenFromPrincipal(any(UserPrincipal.class), eq(86400000L)))
                .thenReturn("mocked.jwt.token");

        AuthResponse response = authService.register(request, null);

        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("mocked.jwt.token");
        assertThat(response.getEmail()).isEqualTo("user@taxease.com");
        verify(userRepository, times(1)).save(any(User.class));
        verify(userRoleRepository, times(1)).save(any(UserRole.class));
        verify(userProfileRepository, times(1)).save(any());
        verify(auditLogRepository, times(1)).save(any());
    }

    @Test
    @DisplayName("Should throw UserAlreadyExistsException when registering with an existing email")
    void testRegisterDuplicateEmail() {
        RegisterRequest request = RegisterRequest.builder()
                .email("user@taxease.com")
                .password("Password@123")
                .fullName("Duplicate User")
                .build();

        when(userRepository.existsByEmail("user@taxease.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request, null))
                .isInstanceOf(UserAlreadyExistsException.class)
                .hasMessageContaining("already exists");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should successfully authenticate valid credentials and return JWT token")
    void testLoginSuccess() {
        LoginRequest request = LoginRequest.builder()
                .email("user@taxease.com")
                .password("Password@123")
                .build();

        UserPrincipal principal = UserPrincipal.builder()
                .id(100L)
                .uuid("test-uuid-100")
                .email("user@taxease.com")
                .fullName("Test Taxpayer")
                .isActive(true)
                .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
                .build();

        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(principal);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(userRepository.findByEmail("user@taxease.com")).thenReturn(Optional.of(sampleUser));
        when(tokenProvider.generateToken(auth)).thenReturn("mocked.login.jwt.token");
        when(tokenProvider.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.login(request, null);

        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("mocked.login.jwt.token");
        assertThat(response.getEmail()).isEqualTo("user@taxease.com");
        verify(auditLogRepository, times(1)).save(any());
    }

    @Test
    @DisplayName("Should throw InvalidCredentialsException on invalid password")
    void testLoginBadCredentials() {
        LoginRequest request = LoginRequest.builder()
                .email("user@taxease.com")
                .password("WrongPassword")
                .build();

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(request, null))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Invalid email or password");
    }

    @Test
    @DisplayName("Should throw AccountSuspendedException when deactivated user attempts to login")
    void testLoginSuspendedAccount() {
        LoginRequest request = LoginRequest.builder()
                .email("suspended@taxease.com")
                .password("Password@123")
                .build();

        UserPrincipal inactivePrincipal = UserPrincipal.builder()
                .id(200L)
                .email("suspended@taxease.com")
                .isActive(false)
                .build();

        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(inactivePrincipal);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);

        assertThatThrownBy(() -> authService.login(request, null))
                .isInstanceOf(AccountSuspendedException.class)
                .hasMessageContaining("deactivated");
    }
}
