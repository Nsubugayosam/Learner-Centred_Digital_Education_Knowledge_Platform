package com.nilechainlabs.authentication.service;

import com.nilechainlabs.authentication.dao.role_permissions_dao;
import com.nilechainlabs.authentication.dao.roles_dao;
import com.nilechainlabs.authentication.dao.user_roles_dao;
import com.nilechainlabs.authentication.dao.users_dao;
import com.nilechainlabs.authentication.dto.RoleRequest;
import com.nilechainlabs.authentication.events.RoleDeletedEvent;
import com.nilechainlabs.authentication.kafka.EventPublisher;
import com.nilechainlabs.authentication.model.role_permissions;
import com.nilechainlabs.authentication.model.roles;
import com.nilechainlabs.authentication.model.user_roles;
import com.nilechainlabs.authentication.repository.roles_repository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;

class RoleFoundationProtectionTest {
    @Test
    void foundationalRolesCannotBeEditedDeactivatedOrDeleted() {
        for (String name : new String[] { "SUPER_ADMIN", "ADMIN", "USER" }) {
            roles_dao rolesDao = mock(roles_dao.class);
            role_permissions_dao grants = mock(role_permissions_dao.class);
            RoleService service = new RoleService(rolesDao, mock(roles_repository.class), grants,
                    mock(user_roles_dao.class), mock(EventPublisher.class));
            UUID id = UUID.randomUUID();
            when(rolesDao.findById(id)).thenReturn(Optional.of(
                    roles.builder().id(id).roleName(name).status("ACTIVE").build()));
            when(rolesDao.findByIdForUpdate(id)).thenReturn(Optional.of(
                    roles.builder().id(id).roleName(name).status("INACTIVE").build()));

            assertThatThrownBy(() -> service.update(id, RoleRequest.builder().description("Changed").build()))
                    .isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> service.changeStatus(id, "INACTIVE", "test", UUID.randomUUID()))
                    .isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> service.deleteById(id, "No longer needed", UUID.randomUUID()))
                    .isInstanceOf(AccessDeniedException.class);
            verify(rolesDao, never()).save(any(roles.class));
            verify(rolesDao, never()).deleteById(id);
            verify(grants, never()).deleteByRoleId(id);
        }
    }

    @Test
    void foundationalPermissionGrantsCannotBeAddedOrRemoved() {
        roles_dao rolesDao = mock(roles_dao.class);
        role_permissions_dao grants = mock(role_permissions_dao.class);
        RolePermissionService service = new RolePermissionService(grants, rolesDao);
        UUID roleId = UUID.randomUUID();
        UUID grantId = UUID.randomUUID();
        when(rolesDao.findById(roleId)).thenReturn(Optional.of(
                roles.builder().id(roleId).roleName("SUPER_ADMIN").build()));
        when(grants.findById(grantId)).thenReturn(Optional.of(
                role_permissions.builder().id(grantId).roleId(roleId).build()));

        assertThatThrownBy(() -> service.create(role_permissions.builder()
                .roleId(roleId).permissionId(UUID.randomUUID()).build()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.deleteById(grantId)).isInstanceOf(AccessDeniedException.class);
        verify(grants, never()).save(any(role_permissions.class));
        verify(grants, never()).deleteById(grantId);
    }

    @Test
    void superAdminUserGrantCannotBeRevokedThroughGenericDelete() {
        roles_dao rolesDao = mock(roles_dao.class);
        user_roles_dao grants = mock(user_roles_dao.class);
        UserRoleService service = new UserRoleService(grants, rolesDao,
                mock(users_dao.class), mock(EventPublisher.class));
        UUID roleId = UUID.randomUUID();
        UUID grantId = UUID.randomUUID();
        when(grants.findById(grantId)).thenReturn(Optional.of(
                user_roles.builder().id(grantId).userId(UUID.randomUUID()).roleId(roleId).build()));
        when(rolesDao.findById(roleId)).thenReturn(Optional.of(
                roles.builder().id(roleId).roleName("SUPER_ADMIN").build()));

        assertThatThrownBy(() -> service.deleteById(grantId)).isInstanceOf(AccessDeniedException.class);
        verify(grants, never()).deleteById(grantId);
    }

    @Test
    void customRoleCanBeEditedWithoutChangingItsName() {
        roles_dao rolesDao = mock(roles_dao.class);
        RoleService service = new RoleService(rolesDao, mock(roles_repository.class),
                mock(role_permissions_dao.class), mock(user_roles_dao.class), mock(EventPublisher.class));
        UUID id = UUID.randomUUID();
        roles custom = roles.builder().id(id).roleName("CURRICULUM_AUTHOR").status("ACTIVE").build();
        when(rolesDao.findById(id)).thenReturn(Optional.of(custom));
        when(rolesDao.save(any(roles.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.update(id, RoleRequest.builder().description("Curriculum author").build());
        verify(rolesDao).save(custom);
    }

    @Test
    void reservedAndInvalidRoleNamesAreRejectedBeforeInsert() {
        roles_dao rolesDao = mock(roles_dao.class);
        RoleService service = new RoleService(rolesDao, mock(roles_repository.class),
                mock(role_permissions_dao.class), mock(user_roles_dao.class), mock(EventPublisher.class));
        assertThatThrownBy(() -> service.create(RoleRequest.builder().roleName("super_admin").build()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.create(RoleRequest.builder().roleName("class-admin!").build()))
                .isInstanceOf(IllegalArgumentException.class);
        verify(rolesDao, never()).save(any(roles.class));
    }

    @Test
    void onlyInactiveUnassignedCustomRoleCanBeDeletedWithActorFact() {
        roles_dao rolesDao = mock(roles_dao.class);
        role_permissions_dao permissions = mock(role_permissions_dao.class);
        user_roles_dao assignments = mock(user_roles_dao.class);
        EventPublisher events = mock(EventPublisher.class);
        RoleService service = new RoleService(rolesDao, mock(roles_repository.class),
                permissions, assignments, events);
        UUID id = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        roles role = roles.builder().id(id).roleName("DISPOSABLE_REVIEWER").status("ACTIVE").build();
        when(rolesDao.findByIdForUpdate(id)).thenReturn(Optional.of(role));

        assertThatThrownBy(() -> service.deleteById(id, "Retired after review", actor))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Deactivate");
        role.setStatus("INACTIVE");
        when(assignments.findByRoleId(id)).thenReturn(java.util.List.of(
                user_roles.builder().roleId(id).userId(UUID.randomUUID()).build()));
        assertThatThrownBy(() -> service.deleteById(id, "Retired after review", actor))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Revoke all");
        verify(rolesDao, never()).deleteById(id);
        when(assignments.findByRoleId(id)).thenReturn(java.util.List.of());
        service.deleteById(id, "Retired after review", actor);
        verify(permissions).deleteByRoleId(id);
        verify(rolesDao).deleteById(id);
        verify(events).publish(eq("education.identity.events"), eq(id.toString()),
                org.mockito.ArgumentMatchers.argThat(payload -> payload instanceof RoleDeletedEvent fact
                        && actor.toString().equals(fact.getDeletedBy())
                        && "Retired after review".equals(fact.getReason())));
    }
}
