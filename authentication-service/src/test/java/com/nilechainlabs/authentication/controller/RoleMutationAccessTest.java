package com.nilechainlabs.authentication.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nilechainlabs.authentication.config.JwtUtils;
import com.nilechainlabs.authentication.config.SecurityConfig;
import com.nilechainlabs.authentication.dto.RoleRequest;
import com.nilechainlabs.authentication.exception.GlobalExceptionHandler;
import com.nilechainlabs.authentication.model.roles;
import com.nilechainlabs.authentication.model.permissions;
import com.nilechainlabs.authentication.model.user_roles;
import com.nilechainlabs.authentication.service.AuthService;
import com.nilechainlabs.authentication.service.LoginHistoryService;
import com.nilechainlabs.authentication.service.PermissionService;
import com.nilechainlabs.authentication.service.RolePermissionService;
import com.nilechainlabs.authentication.service.RoleService;
import com.nilechainlabs.authentication.service.SessionService;
import com.nilechainlabs.authentication.service.UserRoleService;
import com.nilechainlabs.authentication.service.UserService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;

/** Controller-level guard: a permission alone must not allow role escalation. */
@WebMvcTest(controllers = AuthController.class, properties = {
    "spring.security.oauth2.resourceserver.jwt.secret-key="
        + "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL"})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@MockitoBean(types = {UserService.class, RoleService.class, PermissionService.class,
    RolePermissionService.class, UserRoleService.class, AuthService.class,
    SessionService.class, LoginHistoryService.class})
class RoleMutationAccessTest {
  private static final String SECRET =
      "TEST-ONLY-JWT-SECRET-DO-NOT-USE-IN-PRODUCTION-0123456789ABCDEFGHIJKL";

  @Autowired private MockMvc mvc;
  @Autowired private RoleService roleService;
  @Autowired private UserRoleService userRoleService;
  @Autowired private PermissionService permissionService;

  private String token(String role, String permission) {
    JwtUtils jwt = new JwtUtils();
    ReflectionTestUtils.setField(jwt, "jwtSecret", SECRET);
    ReflectionTestUtils.setField(jwt, "jwtExpirationMs", 3600000);
    return jwt.generateToken("admin@example.test", UUID.randomUUID(), "admin",
        List.of(permission), List.of(role));
  }

  @Test
  void adminCannotAssignRoleDespiteRoleAssignPermission() throws Exception {
    mvc.perform(post("/api/v1/auth/user-roles")
            .header("Authorization", "Bearer " + token("ADMIN", "ROLE:ASSIGN"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"userId\":\"" + UUID.randomUUID() + "\",\"roleId\":\""
                + UUID.randomUUID() + "\"}"))
        .andExpect(status().isForbidden());
    verifyNoInteractions(userRoleService);
  }

  @Test
  void adminCannotEditRoleDespiteRoleUpdatePermission() throws Exception {
    mvc.perform(put("/api/v1/auth/roles/" + UUID.randomUUID())
            .header("Authorization", "Bearer " + token("ADMIN", "ROLE:UPDATE"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"roleName\":\"SUPER_ADMIN\"}"))
        .andExpect(status().isForbidden());
    verifyNoInteractions(roleService);
  }

  @Test
  void adminCannotDeleteRoleDespiteRoleManagePermission() throws Exception {
    mvc.perform(delete("/api/v1/auth/roles/" + UUID.randomUUID())
            .header("Authorization", "Bearer " + token("ADMIN", "ROLE:MANAGE"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"reason\":\"Attempted escalation\"}"))
        .andExpect(status().isForbidden());
    verifyNoInteractions(roleService);
  }

  @Test
  void superAdminCanAssignRoleWithPermission() throws Exception {
    when(userRoleService.create(any(user_roles.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    mvc.perform(post("/api/v1/auth/user-roles")
            .header("Authorization", "Bearer " + token("SUPER_ADMIN", "ROLE:ASSIGN"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"userId\":\"" + UUID.randomUUID() + "\",\"roleId\":\""
                + UUID.randomUUID() + "\"}"))
        .andExpect(status().isCreated());
    verify(userRoleService).create(any(user_roles.class));
  }

  @Test
  void superAdminStillNeedsSpecificPermission() throws Exception {
    mvc.perform(post("/api/v1/auth/user-roles")
            .header("Authorization", "Bearer " + token("SUPER_ADMIN", "USER:VIEW"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"userId\":\"" + UUID.randomUUID() + "\",\"roleId\":\""
                + UUID.randomUUID() + "\"}"))
        .andExpect(status().isForbidden());
    verifyNoInteractions(userRoleService);
  }

  @Test
  void roleCreatorAttributionComesFromAuthenticatedActor() throws Exception {
    UUID spoofedActor = UUID.randomUUID();
    when(roleService.create(any(RoleRequest.class)))
        .thenReturn(roles.builder().id(UUID.randomUUID()).roleName("CUSTOM_ROLE").build());
    mvc.perform(post("/api/v1/auth/roles")
            .header("Authorization", "Bearer " + token("SUPER_ADMIN", "ROLE:CREATE"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"roleName\":\"CUSTOM_ROLE\",\"createdBy\":\"" + spoofedActor + "\"}"))
        .andExpect(status().isCreated());
    ArgumentCaptor<RoleRequest> captured = ArgumentCaptor.forClass(RoleRequest.class);
    verify(roleService).create(captured.capture());
    assertThat(captured.getValue().getCreatedBy()).isNotNull().isNotEqualTo(spoofedActor);
  }

  @Test
  void permissionManageClaimWithoutStandingSuperAdminCannotCreateDefinition() throws Exception {
    mvc.perform(post("/api/v1/auth/permissions")
            .header("Authorization", "Bearer " + token("ADMIN", "PERMISSION:MANAGE"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"resource\":\"SYSTEM\",\"action\":\"MANAGE\"}"))
        .andExpect(status().isForbidden());
    verifyNoInteractions(permissionService);
  }

  @Test
  void standingSuperAdminWithPermissionCanCreateDefinition() throws Exception {
    when(permissionService.create(any(permissions.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    mvc.perform(post("/api/v1/auth/permissions")
            .header("Authorization", "Bearer " + token("SUPER_ADMIN", "PERMISSION:MANAGE"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"resource\":\"SYSTEM\",\"action\":\"MANAGE\"}"))
        .andExpect(status().isCreated());
    verify(permissionService).create(any(permissions.class));
  }
}
