package com.taxease.security;

import com.taxease.exception.ResourceForbiddenException;
import com.taxease.exception.UnauthorizedException;
import com.taxease.entity.enums.RoleType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Security Guard for validating that users only access and modify their own resources.
 * Prevents horizontal privilege escalation (IDOR).
 */
@Component("ownershipGuard")
public class ResourceOwnershipGuard {

    public boolean isOwner(Long targetUserId, UserPrincipal principal) {
        if (targetUserId == null || principal == null) {
            return false;
        }
        return targetUserId.equals(principal.getId());
    }

    public boolean isOwnerOrAdmin(Long targetUserId, UserPrincipal principal) {
        if (principal == null) {
            return false;
        }
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(RoleType.ROLE_ADMIN.name()) || a.getAuthority().equals("ROLE_ADMIN"));

        return isAdmin || (targetUserId != null && targetUserId.equals(principal.getId()));
    }

    public void verifyOwnership(Long targetUserId, UserPrincipal principal) {
        if (!isOwner(targetUserId, principal)) {
            throw new UnauthorizedException("Access denied: You can only access and modify your own data");
        }
    }

    public void verifyUserOwnership(Long targetUserId, UserPrincipal principal) {
        verifyOwnership(targetUserId, principal);
    }

    public UserPrincipal getAuthenticatedPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal) {
            return (UserPrincipal) auth.getPrincipal();
        }
        return null;
    }
}
