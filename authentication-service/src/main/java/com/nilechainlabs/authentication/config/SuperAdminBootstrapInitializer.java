package com.nilechainlabs.authentication.config;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.nilechainlabs.authentication.model.permissions;
import com.nilechainlabs.authentication.model.role_permissions;
import com.nilechainlabs.authentication.model.roles;
import com.nilechainlabs.authentication.model.user_roles;
import com.nilechainlabs.authentication.model.users;
import com.nilechainlabs.authentication.repository.permissions_repository;
import com.nilechainlabs.authentication.repository.role_permissions_repository;
import com.nilechainlabs.authentication.repository.roles_repository;
import com.nilechainlabs.authentication.repository.user_roles_repository;
import com.nilechainlabs.authentication.repository.users_repository;

import lombok.extern.slf4j.Slf4j;

/**
 * Seeds the platform's fixed RBAC vocabulary — the baseline permission catalog, the three standing
 * roles ({@code SUPER_ADMIN}, {@code ADMIN}, {@code USER}) with their permission assignments, and
 * exactly two super-admin accounts. Deliberately runs in EVERY profile, including prod — unlike
 * {@link DemoDataInitializer}, which is gated {@code @Profile("!prod")}. Without this, a sealed
 * prod deployment boots with zero users and zero permission rows: nobody could ever log in to
 * create the first account, and no role could carry a real authority set even if one somehow
 * existed. These two admins are the platform's bootstrap floor — everything else (learner profiles,
 * organisation memberships, other staff) is created through the platform itself once someone can
 * log in, not seeded here.
 *
 * <p>Authentication Service owns {@code User}/{@code Credentials}/{@code Roles}/
 * {@code Permissions} only (AGENTS.md §7) — it deliberately does not seed Learner, Organisation
 * Membership, Teacher Relationship, or Coaching Relationship roles. Those are relationships owned
 * by future services (Learner, Organisation), not standing Authentication roles (AGENTS.md §86:
 * Role ≠ Relationship).
 *
 * <p>Credentials: {@code application.yml} gives dev-safe defaults. {@code application-prod.yml}
 * removes those defaults entirely, so a prod boot fails loudly if
 * {@code SUPERADMIN_1_EMAIL}/{@code SUPERADMIN_1_PASSWORD}/{@code SUPERADMIN_2_EMAIL}/
 * {@code SUPERADMIN_2_PASSWORD} aren't set — the same fail-fast pattern used for
 * {@code JWT_SECRET}. {@code @Order(0)} guarantees this runs before {@code DemoDataInitializer}
 * (which assumes the permission catalog and roles already exist), regardless of bean-registration
 * order.
 */
@Slf4j
@Order(0)
@Component
public class SuperAdminBootstrapInitializer implements ApplicationRunner {

    private static final String ROLE_SUPER_ADMIN = "SUPER_ADMIN";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_USER = "USER";

    private final permissions_repository permissionsRepository;
    private final roles_repository rolesRepository;
    private final role_permissions_repository rolePermissionsRepository;
    private final users_repository userRepository;
    private final user_roles_repository userRolesRepository;
    private final PasswordEncoder passwordEncoder;
    private final String admin1Email;
    private final String admin1Password;
    private final String admin2Email;
    private final String admin2Password;

    // Constructor injection (not @Value-on-field) so this class is unit-testable with plain
    // `new` + mocks, no Spring context or reflection required.
    public SuperAdminBootstrapInitializer(
            permissions_repository permissionsRepository,
            roles_repository rolesRepository,
            role_permissions_repository rolePermissionsRepository,
            users_repository userRepository,
            user_roles_repository userRolesRepository,
            PasswordEncoder passwordEncoder,
            @Value("${bootstrap.superadmin.admin1.email}") String admin1Email,
            @Value("${bootstrap.superadmin.admin1.password}") String admin1Password,
            @Value("${bootstrap.superadmin.admin2.email}") String admin2Email,
            @Value("${bootstrap.superadmin.admin2.password}") String admin2Password) {
        this.permissionsRepository = permissionsRepository;
        this.rolesRepository = rolesRepository;
        this.rolePermissionsRepository = rolePermissionsRepository;
        this.userRepository = userRepository;
        this.userRolesRepository = userRolesRepository;
        this.passwordEncoder = passwordEncoder;
        this.admin1Email = admin1Email;
        this.admin1Password = admin1Password;
        this.admin2Email = admin2Email;
        this.admin2Password = admin2Password;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("Bootstrapping platform permission catalog, standing roles, and super-admin accounts...");
        seedPermissions();
        roles superAdmin = seedRoleWithPermissions(ROLE_SUPER_ADMIN,
                "Super administrator — every permission on the platform", allPermissionKeys());
        seedRoleWithPermissions(ROLE_ADMIN, "Platform administrator", Set.of(
                "USER:VIEW", "USER:CREATE", "USER:UPDATE", "USER:DEACTIVATE", "USER:MANAGE",
                "ROLE:VIEW", "ROLE:CREATE", "ROLE:UPDATE", "ROLE:ASSIGN",
                "PERMISSION:VIEW",
                "PROFILE:VIEW_OWN", "PROFILE:UPDATE_OWN",
                "NOTIFICATION:VIEW_OWN",
                "AUDIT:VIEW",
                "SYSTEM_CONFIG:VIEW",
                "PERMISSION:EXPORT", "ROLE:EXPORT", "USER:EXPORT"));
        // Baseline authenticated-user role — self-service only. Deliberately not named/scoped as
        // "LEARNER": Authentication owns User/Credentials/Roles/Permissions, not Learner Profile
        // (AGENTS.md §7-8). A future Learner Service assigns/derives learner-specific context
        // separately; this role must not become a substitute for it.
        seedRoleWithPermissions(ROLE_USER, "Baseline authenticated user — self-service only", Set.of(
                "PROFILE:VIEW_OWN", "PROFILE:UPDATE_OWN",
                "NOTIFICATION:VIEW_OWN"));

        seedSuperAdmin(superAdmin, admin1Email, admin1Password, "Super", "Admin1", "super.admin1");
        seedSuperAdmin(superAdmin, admin2Email, admin2Password, "Super", "Admin2", "super.admin2");
        log.info("Super-admin bootstrap complete.");
    }

    // ── PERMISSIONS ──────────────────────────────────────────────────────────
    // Platform-level RBAC vocabulary: users, roles, permissions, and account self-service only.
    // Domain-specific permissions (learner, organisation, curriculum, ...) are owned and seeded by
    // their respective future services, not by Authentication Service.

    private void seedPermissions() {
        String[][] allPermissions = {
            {"USER", "VIEW", "View users"},
            {"USER", "CREATE", "Create new users"},
            {"USER", "UPDATE", "Update users"},
            {"USER", "DEACTIVATE", "Deactivate users"},
            {"USER", "MANAGE", "Full user lifecycle management"},
            {"ROLE", "VIEW", "View roles"},
            {"ROLE", "CREATE", "Create new roles"},
            {"ROLE", "UPDATE", "Update roles"},
            {"ROLE", "ASSIGN", "Assign roles to users"},
            {"ROLE", "MANAGE", "Full role lifecycle management, including deletion"},
            {"PERMISSION", "VIEW", "View permissions"},
            {"PERMISSION", "MANAGE", "Create, update, and delete permissions"},
            {"PROFILE", "VIEW_OWN", "View one's own profile"},
            {"PROFILE", "UPDATE_OWN", "Update one's own profile"},
            {"NOTIFICATION", "VIEW_OWN", "View one's own notifications"},
            {"AUDIT", "VIEW", "View audit/login history"},
            {"SYSTEM_CONFIG", "VIEW", "View system/runtime configuration (e.g. log levels)"},
            // Exporting is a distinct, more sensitive action than on-screen viewing (CSV export
            // endpoints on ExportController), so it is gated separately from the *:VIEW permissions.
            {"PERMISSION", "EXPORT", "Export the role x permission matrix"},
            {"ROLE", "EXPORT", "Export a role's assigned members"},
            {"USER", "EXPORT", "Export a user's login history"},
        };

        for (String[] p : allPermissions) {
            permissionsRepository.findByResourceAndAction(p[0], p[1]).ifPresentOrElse(existing -> {
                if (!p[2].equals(existing.getDescription())) {
                    existing.setDescription(p[2]);
                    permissionsRepository.save(existing);
                }
            }, () -> permissionsRepository.save(permissions.builder()
                    .resource(p[0]).action(p[1]).description(p[2])
                    .build()));
        }
    }

    private Set<String> allPermissionKeys() {
        Set<String> keys = new LinkedHashSet<>();
        for (permissions p : permissionsRepository.findAll()) {
            keys.add(p.getResource() + ":" + p.getAction());
        }
        return keys;
    }

    // ── ROLES ────────────────────────────────────────────────────────────────

    private roles seedRoleWithPermissions(String roleName, String description, Set<String> permissionKeys) {
        roles role = rolesRepository.findByRoleName(roleName).orElseGet(() ->
                rolesRepository.save(roles.builder()
                        .roleName(roleName)
                        .description(description)
                        .status("ACTIVE")
                        .build()));

        List<role_permissions> existing = rolePermissionsRepository.findByRoleId(role.getId());
        for (permissions perm : permissionsRepository.findAll()) {
            String key = perm.getResource() + ":" + perm.getAction();
            if (!permissionKeys.contains(key)) {
                continue;
            }
            boolean already = existing.stream().anyMatch(rp -> rp.getPermissionId().equals(perm.getId()));
            if (!already) {
                rolePermissionsRepository.save(role_permissions.builder()
                        .roleId(role.getId()).permissionId(perm.getId()).build());
            }
        }
        return role;
    }

    // ── SUPER-ADMIN ACCOUNTS ────────────────────────────────────────────────

    private void seedSuperAdmin(roles role, String email, String password,
                                 String firstName, String lastName, String usernameBase) {
        users u = userRepository.findByUsername(usernameBase)
            .or(() -> userRepository.findByEmail(email))
            .orElseGet(() -> userRepository.save(users.builder()
                .username(usernameBase)
                .email(email)
                .passwordHash(passwordEncoder.encode(password))
                .firstName(firstName)
                .lastName(lastName)
                .status("ACTIVE")
                .forcePasswordChange(true)
                .build()));

        // Existing accounts are left untouched to avoid restart-time password/flag resets.
        boolean hasRole = userRolesRepository.findByUserId(u.getId()).stream()
                .anyMatch(link -> link.getRoleId().equals(role.getId()));
        if (!hasRole) {
            userRolesRepository.save(user_roles.builder().userId(u.getId()).roleId(role.getId()).build());
        }
    }
}
