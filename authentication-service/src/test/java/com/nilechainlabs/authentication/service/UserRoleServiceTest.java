package com.nilechainlabs.authentication.service;

import com.nilechainlabs.authentication.dao.roles_dao;
import com.nilechainlabs.authentication.dao.user_roles_dao;
import com.nilechainlabs.authentication.dao.users_dao;
import com.nilechainlabs.authentication.events.UserRoleAssignedEvent;
import com.nilechainlabs.authentication.events.UserRoleRevokedEvent;
import com.nilechainlabs.authentication.kafka.EventPublisher;
import com.nilechainlabs.authentication.model.roles;
import com.nilechainlabs.authentication.model.user_roles;
import com.nilechainlabs.authentication.model.users;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserRoleServiceTest {
    private final user_roles_dao grants = mock(user_roles_dao.class);
    private final roles_dao rolesDao = mock(roles_dao.class);
    private final users_dao usersDao = mock(users_dao.class);
    private final EventPublisher events = mock(EventPublisher.class);
    private final UserRoleService service = new UserRoleService(grants, rolesDao, usersDao, events);

    @AfterEach
    void clearContext() { SecurityContextHolder.clearContext(); }

    private void actor(UUID id) {
        Jwt jwt = Jwt.withTokenValue("test").header("alg", "none")
                .subject("actor@example.test").claim("userId", id.toString()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @Test
    void selfAssignmentAndDuplicateGrantAreRejected() {
        UUID actorId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        actor(actorId);
        assertThatThrownBy(() -> service.create(user_roles.builder()
                .userId(actorId).roleId(roleId).build())).isInstanceOf(AccessDeniedException.class);

        UUID targetId = UUID.randomUUID();
        when(usersDao.findById(targetId)).thenReturn(Optional.of(
                users.builder().id(targetId).username("target").build()));
        when(rolesDao.findByIdForUpdate(roleId)).thenReturn(Optional.of(
                roles.builder().id(roleId).roleName("REVIEWER").status("ACTIVE").build()));
        when(grants.findByUserId(targetId)).thenReturn(List.of(
                user_roles.builder().userId(targetId).roleId(roleId).build()));
        assertThatThrownBy(() -> service.create(user_roles.builder()
                .userId(targetId).roleId(roleId).build()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("already has");
        verify(grants, never()).save(any(user_roles.class));
    }

    @Test
    void grantAndRevokePublishActorAttributedEvents() {
        UUID actorId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        UUID grantId = UUID.randomUUID();
        actor(actorId);
        when(usersDao.findById(targetId)).thenReturn(Optional.of(
                users.builder().id(targetId).username("target").build()));
        when(rolesDao.findById(roleId)).thenReturn(Optional.of(
                roles.builder().id(roleId).roleName("REVIEWER").status("ACTIVE").build()));
        when(rolesDao.findByIdForUpdate(roleId)).thenReturn(Optional.of(
                roles.builder().id(roleId).roleName("REVIEWER").status("ACTIVE").build()));
        when(grants.save(any(user_roles.class))).thenReturn(user_roles.builder()
                .id(grantId).userId(targetId).roleId(roleId).build());

        user_roles created = service.create(user_roles.builder().userId(targetId).roleId(roleId).build());
        assertThat(created.getId()).isEqualTo(grantId);
        verify(events).publish(eq("education.identity.events"), eq(targetId.toString()),
                org.mockito.ArgumentMatchers.argThat(payload -> payload instanceof UserRoleAssignedEvent event
                        && actorId.toString().equals(event.getAssignedBy())));

        when(grants.findById(grantId)).thenReturn(Optional.of(created));
        service.deleteById(grantId);
        verify(grants).deleteById(grantId);
        verify(events).publish(eq("education.identity.events"), eq(targetId.toString()),
                org.mockito.ArgumentMatchers.argThat(payload -> payload instanceof UserRoleRevokedEvent event
                        && actorId.toString().equals(event.getRevokedBy())));
    }
}
