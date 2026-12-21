package com.nilechainlabs.authentication.service;

import com.nilechainlabs.authentication.kafka.EventPublisher;
import com.nilechainlabs.authentication.events.UserUpdatedEvent;
import com.nilechainlabs.authentication.kafka.KafkaTopicConstants;
import com.nilechainlabs.authentication.dao.role_permissions_dao;
import com.nilechainlabs.authentication.dao.user_roles_dao;
import com.nilechainlabs.authentication.dao.users_dao;
import com.nilechainlabs.authentication.dto.UserRequest;
import com.nilechainlabs.authentication.dto.UserImportRow;
import com.nilechainlabs.authentication.model.roles;
import com.nilechainlabs.authentication.model.users;
import com.nilechainlabs.authentication.repository.roles_repository;
import com.nilechainlabs.authentication.repository.users_repository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

/**
 * Immediate mid-session lockout: moving a user out of ACTIVE — via the dedicated status endpoint
 * or the generic user-edit endpoint — must revoke every live refresh session for that user at
 * once, so no logged-in device can silently refresh its way back in. Reactivation (→ ACTIVE)
 * deliberately revokes nothing: login already re-checks status from the DB.
 */
class UserServiceStatusRevocationTest {

    private users_dao usersDao;
    private users_repository usersRepository;
    private user_roles_dao userRolesDao;
    private RoleService roleService;
    private LoginHistoryService loginHistoryService;
    private EventPublisher eventPublisher;
    private SessionService sessionService;
    private UserService userService;

    private users targetUser;

    @BeforeEach
    void setUp() {
        usersDao = mock(users_dao.class);
        usersRepository = mock(users_repository.class);
        userRolesDao = mock(user_roles_dao.class);
        roleService = mock(RoleService.class);
        loginHistoryService = mock(LoginHistoryService.class);
        eventPublisher = mock(EventPublisher.class);
        sessionService = mock(SessionService.class);

        userService = new UserService(
                usersDao,
                userRolesDao,
                roleService,
                mock(PasswordEncoder.class),
                mock(roles_repository.class),
                usersRepository,
                mock(role_permissions_dao.class),
                mock(PermissionService.class),
                loginHistoryService,
                eventPublisher,
                mock(PasswordPolicyService.class),
                sessionService);

        targetUser = users.builder()
                .id(UUID.randomUUID())
                .username("member1")
                .email("member1@example.com")
                .status("ACTIVE")
                .build();

        when(usersDao.findById(targetUser.getId())).thenReturn(Optional.of(targetUser));
        when(usersDao.save(any(users.class))).thenAnswer(invocation -> invocation.getArgument(0));
        // toEnrichedResponse resolves roles for the response payload.
        when(userRolesDao.findByUserId(any(UUID.class))).thenReturn(List.of());
        when(roleService.findAll()).thenReturn(List.<roles>of());
    }

    @Test
    void suspendingUserRevokesAllActiveSessionsImmediately() {
        userService.changeStatus(targetUser.getId(), "SUSPENDED", "policy breach",
                UUID.randomUUID(), "127.0.0.1", "ua");

        verify(sessionService).revokeAllForUser(eq(targetUser.getId()), isNull(),
                eq(SessionService.REASON_USER_REVOKED));
    }

    @Test
    void genericUpdateCannotBypassStatusOrRoleOperations() {
        UserRequest request = UserRequest.builder().status("INACTIVE").build();
        assertThatThrownBy(() -> userService.update(targetUser.getId(), request))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> userService.update(targetUser.getId(),
                UserRequest.builder().roleName("SUPER_ADMIN").build()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> userService.update(targetUser.getId(),
                UserRequest.builder().password("ChangedPassword123!").build()))
                .isInstanceOf(IllegalArgumentException.class);
        verify(usersDao, never()).save(any(users.class));
        assertThat(targetUser.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void accountEditPublishesActorAndChangedFieldNamesWithoutValues() {
        UUID actor = UUID.randomUUID();
        targetUser.setFirstName("Before");
        userService.update(targetUser.getId(), UserRequest.builder()
                .firstName("After").updatedBy(actor).build());

        ArgumentCaptor<UserUpdatedEvent> event = ArgumentCaptor.forClass(UserUpdatedEvent.class);
        verify(eventPublisher).publish(eq(KafkaTopicConstants.AUTHENTICATION_EVENTS),
                eq(targetUser.getId().toString()), event.capture());
        assertThat(event.getValue().getUserId()).isEqualTo(targetUser.getId());
        assertThat(event.getValue().getChangedBy()).isEqualTo(actor.toString());
        assertThat(event.getValue().getChangedFields()).containsExactly("firstName");

        userService.update(targetUser.getId(), UserRequest.builder()
                .firstName("After").updatedBy(actor).build());
        verify(eventPublisher).publish(eq(KafkaTopicConstants.AUTHENTICATION_EVENTS),
                eq(targetUser.getId().toString()), any(UserUpdatedEvent.class));
    }

    @Test
    void accountEditRejectsBlankOrOversizedDetailsBeforeSave() {
        assertThatThrownBy(() -> userService.update(targetUser.getId(),
                UserRequest.builder().firstName(" ").build()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> userService.update(targetUser.getId(),
                UserRequest.builder().phoneNumber("1".repeat(33)).build()))
                .isInstanceOf(IllegalArgumentException.class);
        verify(usersDao, never()).save(any(users.class));
        verify(eventPublisher, never()).publish(eq(KafkaTopicConstants.AUTHENTICATION_EVENTS),
                any(String.class), any(UserUpdatedEvent.class));
    }

    @Test
    void accountEditRejectsDuplicateIdentifiersBeforeSave() {
        when(usersRepository.existsByUsername("already-used")).thenReturn(true);
        when(usersRepository.existsByEmail("already@example.test")).thenReturn(true);
        assertThatThrownBy(() -> userService.update(targetUser.getId(),
                UserRequest.builder().username("already-used").build()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Username already exists");
        assertThatThrownBy(() -> userService.update(targetUser.getId(),
                UserRequest.builder().email("already@example.test").build()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Email already exists");
        verify(usersDao, never()).save(any(users.class));
    }

    @Test
    void ordinaryCreatorCannotAssignSuperAdminRole() {
        assertThatThrownBy(() -> userService.create(UserRequest.builder()
                .username("new-super").email("new-super@example.test").roleName("SUPER_ADMIN").build()))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(usersDao, never()).save(any(users.class));
    }

    @Test
    void ordinaryCreatorCannotChooseNewUsersPasswordOrSkipSetup() {
        assertThatThrownBy(() -> userService.create(UserRequest.builder()
                .username("new-user").email("new-user@example.test").roleName("USER")
                .password("KnownPassword123!").build()))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        assertThatThrownBy(() -> userService.create(UserRequest.builder()
                .username("new-user").email("new-user@example.test").roleName("USER")
                .forcePasswordChange(false).build()))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(usersDao, never()).save(any(users.class));
    }

    @Test
    void bulkImportRejectsPrivilegedRoleAndPasswordBeforeInsertingAnyRow() {
        var safe = UserImportRow.builder().username("safe-user").email("safe@example.test")
                .firstName("Safe").lastName("User").roleName("USER").build();
        var elevated = UserImportRow.builder().username("elevated-user").email("elevated@example.test")
                .firstName("Elevated").lastName("User").roleName("SUPER_ADMIN").build();
        var result = userService.bulkImport(List.of(safe, elevated), UUID.randomUUID());
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getCreatedCount()).isZero();
        assertThat(result.getErrors()).anySatisfy(error ->
                assertThat(error.getMessage()).contains("privileged account"));
        verify(usersDao, never()).save(any(users.class));

        var password = UserImportRow.builder().username("password-user").email("password@example.test")
                .firstName("Password").lastName("User").roleName("USER")
                .password("KnownPassword123!").build();
        assertThat(userService.bulkImport(List.of(password), UUID.randomUUID()).isSuccess()).isFalse();
        verify(usersDao, never()).save(any(users.class));
    }

    @Test
    void adminCannotChangeSuperAdminStatusAndNobodyCanChangeTheirOwn() {
        UUID actorId = UUID.randomUUID();
        UUID superRoleId = UUID.randomUUID();
        when(userRolesDao.findByUserId(targetUser.getId())).thenReturn(List.of(
                com.nilechainlabs.authentication.model.user_roles.builder()
                        .roleId(superRoleId).userId(targetUser.getId()).build()));
        when(roleService.findById(superRoleId)).thenReturn(Optional.of(
                roles.builder().id(superRoleId).roleName("SUPER_ADMIN").build()));
        assertThatThrownBy(() -> userService.changeStatus(targetUser.getId(), "SUSPENDED", "test",
                actorId, "127.0.0.1", "ua"))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        assertThatThrownBy(() -> userService.changeStatus(targetUser.getId(), "INACTIVE", "test",
                targetUser.getId(), "127.0.0.1", "ua"))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(usersDao, never()).save(any(users.class));
    }

    @Test
    void separateSuperAdminCanChangeProtectedAccountStatus() {
        UUID actorId = UUID.randomUUID();
        UUID superRoleId = UUID.randomUUID();
        com.nilechainlabs.authentication.model.user_roles link =
                com.nilechainlabs.authentication.model.user_roles.builder()
                        .roleId(superRoleId).userId(targetUser.getId()).build();
        when(userRolesDao.findByUserId(targetUser.getId())).thenReturn(List.of(link));
        when(userRolesDao.findByUserId(actorId)).thenReturn(List.of(link));
        when(roleService.findById(superRoleId)).thenReturn(Optional.of(
                roles.builder().id(superRoleId).roleName("SUPER_ADMIN").build()));
        userService.changeStatus(targetUser.getId(), "SUSPENDED", "review", actorId, "127.0.0.1", "ua");
        verify(usersDao).save(any(users.class));
    }

    @Test
    void reactivatingUserDoesNotRevokeAnything() {
        targetUser.setStatus("SUSPENDED");

        userService.changeStatus(targetUser.getId(), "ACTIVE", null,
                UUID.randomUUID(), "127.0.0.1", "ua");

        verify(sessionService, never()).revokeAllForUser(any(UUID.class), any(UUID.class), any(String.class));
    }
}
