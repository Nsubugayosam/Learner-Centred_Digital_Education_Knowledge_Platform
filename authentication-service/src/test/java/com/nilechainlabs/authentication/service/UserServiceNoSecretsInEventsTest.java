package com.nilechainlabs.authentication.service;

import com.nilechainlabs.authentication.dao.role_permissions_dao;
import com.nilechainlabs.authentication.dao.user_roles_dao;
import com.nilechainlabs.authentication.dao.users_dao;
import com.nilechainlabs.authentication.dto.UserRequest;
import com.nilechainlabs.authentication.events.NotificationRequestedEvent;
import com.nilechainlabs.authentication.kafka.EventPublisher;
import com.nilechainlabs.authentication.model.roles;
import com.nilechainlabs.authentication.model.users;
import com.nilechainlabs.authentication.repository.roles_repository;
import com.nilechainlabs.authentication.repository.users_repository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * RISK-026: an admin-created account must never put a password, generated or admin-supplied, into a
 * Kafka event. The person chooses their own through the reset-code flow.
 */
class UserServiceNoSecretsInEventsTest {

    private static final String SUPPLIED = "Admin-Chosen#Secret42";
    private static final String GENERATED = "Generated#Temp99xx";

    private List<Object> publishedNotifications(String suppliedPassword) {
        users_dao usersDao = mock(users_dao.class);
        user_roles_dao userRolesDao = mock(user_roles_dao.class);
        roles_repository rolesRepository = mock(roles_repository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        PasswordPolicyService policy = mock(PasswordPolicyService.class);
        EventPublisher publisher = mock(EventPublisher.class);

        when(policy.generateTemporaryPassword()).thenReturn(GENERATED);
        when(encoder.encode(anyString())).thenReturn("hashed");
        when(usersDao.save(any(users.class))).thenAnswer(call -> {
            users saved = call.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });
        roles role = roles.builder().id(UUID.randomUUID()).roleName("USER").build();
        when(rolesRepository.findByRoleName("USER")).thenReturn(Optional.of(role));

        UserService service = new UserService(usersDao, userRolesDao, mock(RoleService.class), encoder,
                rolesRepository, mock(users_repository.class), mock(role_permissions_dao.class),
                mock(PermissionService.class), mock(LoginHistoryService.class), publisher, policy,
                mock(SessionService.class));

        service.create(UserRequest.builder().username("new.person").email("new.person@example.test")
                .firstName("New").lastName("Person").roleName("USER").password(suppliedPassword).build());

        ArgumentCaptor<Object> payloads = ArgumentCaptor.forClass(Object.class);
        verify(publisher, atLeastOnce()).publish(anyString(), anyString(), payloads.capture());
        return payloads.getAllValues().stream().filter(NotificationRequestedEvent.class::isInstance).toList();
    }

    @Test
    void generatedPasswordIsNeverPublished() {
        List<Object> events = publishedNotifications(null);
        assertThat(events).hasSize(1);
        assertThat(events.get(0).toString()).doesNotContain(GENERATED).doesNotContain("temporaryPassword");
    }

    @Test
    void adminSuppliedPasswordIsNeverPublished() {
        List<Object> events = publishedNotifications(SUPPLIED);
        assertThat(events).hasSize(1);
        assertThat(events.get(0).toString()).doesNotContain(SUPPLIED).doesNotContain("temporaryPassword");
    }
}
