package vn.bluemoon.tenant;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.bluemoon.security.TenantUserDetails;

public final class TenantContext {
    private TenantContext() { }

    public static boolean isSuperAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_SUPER_ADMIN".equals(a.getAuthority()) || "ROLE_ADMIN".equals(a.getAuthority()));
    }

    public static Long buildingId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof TenantUserDetails user)) return null;
        return user.getBuildingId();
    }

    public static Long currentBuildingId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return buildingId(authentication);
    }

    public static boolean isCurrentSuperAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return isSuperAdmin(authentication);
    }

    public static void requireBuilding(Authentication authentication) {
        if (!isSuperAdmin(authentication) && buildingId(authentication) == null) {
            throw new IllegalStateException("Tài khoản chưa được gắn với chung cư.");
        }
    }
}