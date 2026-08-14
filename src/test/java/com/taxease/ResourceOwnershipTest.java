package com.taxease;

import com.taxease.dto.request.ChangePasswordRequest;
import com.taxease.dto.request.UpdateProfileRequest;
import com.taxease.dto.response.UserProfileResponse;
import com.taxease.entity.Role;
import com.taxease.entity.User;
import com.taxease.entity.UserProfile;
import com.taxease.entity.UserRole;
import com.taxease.entity.enums.RoleType;
import com.taxease.exception.BadRequestException;
import com.taxease.exception.InvalidCredentialsException;
import com.taxease.exception.ResourceForbiddenException;
import com.taxease.repository.AuditLogRepository;
import com.taxease.repository.UserProfileRepository;
import com.taxease.repository.UserRepository;
import com.taxease.security.ResourceOwnershipGuard;
import com.taxease.security.UserPrincipal;
import com.taxease.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResourceOwnershipTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserProfileRepository userProfileRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Spy
    private ResourceOwnershipGuard ownershipGuard;

    @InjectMocks
    private UserServiceImpl userService;

    private User userA;
    private User userB;
    private UserPrincipal principalA;
    private UserPrincipal principalAdmin;

    @BeforeEach
    void setUp() {
        Role userRole = Role.builder().id(1L).name(RoleType.ROLE_USER).build();
        Role adminRole = Role.builder().id(2L).name(RoleType.ROLE_ADMIN).build();

        userA = User.builder()
                .id(1L)
                .uuid("uuid-user-a")
                .email("userA@taxease.com")
                .fullName("User Alpha")
                .passwordHash("$2a$12$hashA")
                .isActive(true)
                .build();
        userA.getUserRoles().add(UserRole.builder().user(userA).role(userRole).build());
        userA.setProfile(UserProfile.builder().user(userA).panNumber("AAAAA1111A").city("Delhi").build());

        userB = User.builder()
                .id(2L)
                .uuid("uuid-user-b")
                .email("userB@taxease.com")
                .fullName("User Beta")
                .passwordHash("$2a$12$hashB")
                .isActive(true)
                .build();
        userB.getUserRoles().add(UserRole.builder().user(userB).role(userRole).build());
        userB.setProfile(UserProfile.builder().user(userB).panNumber("BBBBB2222B").city("Pune").build());

        principalA = UserPrincipal.builder()
                .id(1L)
                .email("userA@taxease.com")
                .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
                .build();

        principalAdmin = UserPrincipal.builder()
                .id(999L)
                .email("admin@taxease.com")
                .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .build();
    }

    @Test
    @DisplayName("User A should be able to view their own profile")
    void testUserCanViewOwnProfile() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(userA));

        UserProfileResponse response = userService.getUserProfileById(1L, principalA);

        assertThat(response).isNotNull();
        assertThat(response.getEmail()).isEqualTo("userA@taxease.com");
        assertThat(response.getPanNumber()).isEqualTo("AAAAA1111A");
    }

    @Test
    @DisplayName("User A must be FORBIDDEN from viewing User B's profile")
    void testUserCannotViewOtherUserProfile() {
        assertThatThrownBy(() -> userService.getUserProfileById(2L, principalA))
                .isInstanceOf(ResourceForbiddenException.class)
                .hasMessageContaining("Access denied: You can only access and modify your own data");

        verify(userRepository, never()).findById(2L);
    }

    @Test
    @DisplayName("Admin should be able to view User B's profile")
    void testAdminCanViewAnyProfile() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(userB));

        UserProfileResponse response = userService.getUserProfileById(2L, principalAdmin);

        assertThat(response).isNotNull();
        assertThat(response.getEmail()).isEqualTo("userB@taxease.com");
    }

    @Test
    @DisplayName("User A must be FORBIDDEN from updating User B's profile")
    void testUserCannotUpdateOtherUserProfile() {
        UpdateProfileRequest request = UpdateProfileRequest.builder()
                .fullName("Hacked Name")
                .build();

        assertThatThrownBy(() -> userService.updateProfile(2L, request, principalA, null))
                .isInstanceOf(ResourceForbiddenException.class)
                .hasMessageContaining("Access denied");

        verify(userProfileRepository, never()).save(any());
    }

    @Test
    @DisplayName("User A must be FORBIDDEN from changing User B's password")
    void testUserCannotChangeOtherUserPassword() {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("OldPass@123")
                .newPassword("NewPass@123")
                .confirmPassword("NewPass@123")
                .build();

        assertThatThrownBy(() -> userService.changePassword(2L, request, principalA, null))
                .isInstanceOf(ResourceForbiddenException.class);
    }

    @Test
    @DisplayName("Should reject password change if new password and confirmation do not match")
    void testPasswordConfirmationMismatch() {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("OldPass@123")
                .newPassword("NewPass@123")
                .confirmPassword("DifferentPass@123")
                .build();

        assertThatThrownBy(() -> userService.changePassword(1L, request, principalA, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("do not match");
    }

    @Test
    @DisplayName("Should reject password change if current password is wrong")
    void testIncorrectCurrentPassword() {
        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .currentPassword("WrongCurrentPass")
                .newPassword("NewPass@123")
                .confirmPassword("NewPass@123")
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(userA));
        when(passwordEncoder.matches("WrongCurrentPass", "$2a$12$hashA")).thenReturn(false);

        assertThatThrownBy(() -> userService.changePassword(1L, request, principalA, null))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Current password is incorrect");
    }
}
