package com.nilechainlabs.authentication.service;

import com.nilechainlabs.authentication.dao.user_roles_dao;
import com.nilechainlabs.authentication.dao.roles_dao;
import com.nilechainlabs.authentication.dao.users_dao;
import com.nilechainlabs.authentication.events.UserRoleAssignedEvent;
import com.nilechainlabs.authentication.events.UserRoleRevokedEvent;
import com.nilechainlabs.authentication.kafka.EventPublisher;
import com.nilechainlabs.authentication.kafka.KafkaTopicConstants;
import com.nilechainlabs.authentication.model.user_roles;
import com.nilechainlabs.authentication.security.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class UserRoleService {
    private final user_roles_dao userRolesDao;
    private final roles_dao rolesDao;
    private final users_dao usersDao;
    private final EventPublisher eventPublisher;

    @Transactional
    public user_roles create(user_roles entity) {
        if (entity.getUserId() == null || entity.getRoleId() == null) {
            throw new IllegalArgumentException("User and role are required");
        }
        UUID actorId = RequestContext.getUserId();
        if (entity.getUserId().equals(actorId)) {
            throw new AccessDeniedException("Assigning yourself a role is forbidden");
        }
        var user = usersDao.findById(entity.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        // Serialize grants with role deletion so an assignment cannot race an unassigned-role check.
        var role = rolesDao.findByIdForUpdate(entity.getRoleId())
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        if (!"ACTIVE".equals(role.getStatus())) {
            throw new IllegalArgumentException("Role is inactive");
        }
        if (userRolesDao.findByUserId(entity.getUserId()).stream()
                .anyMatch(existing -> existing.getRoleId().equals(entity.getRoleId()))) {
            throw new IllegalArgumentException("User already has this role");
        }
        user_roles saved = userRolesDao.save(user_roles.builder()
                .userId(entity.getUserId()).roleId(entity.getRoleId()).build());
        eventPublisher.publish(KafkaTopicConstants.AUTHENTICATION_EVENTS, user.getId().toString(),
                UserRoleAssignedEvent.builder().userId(user.getId()).username(user.getUsername())
                        .roleId(role.getId()).roleName(role.getRoleName())
                        .assignedBy(actorId == null ? null : actorId.toString())
                        .assignedAt(Instant.now()).build());
        return saved;
    }

    public Optional<user_roles> findById(UUID id) {
        return userRolesDao.findById(id);
    }

    public List<user_roles> findAll() {
        return userRolesDao.findAll();
    }

    public List<user_roles> findByUserId(UUID userId) {
        return userRolesDao.findByUserId(userId);
    }

    public List<user_roles> findByRoleId(UUID roleId) {
        return userRolesDao.findByRoleId(roleId);
    }

    @Transactional
    public void deleteById(UUID id) {
        var grant = userRolesDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User role grant not found"));
        var role = rolesDao.findById(grant.getRoleId())
                .orElseThrow(() -> new IllegalArgumentException("Role not found"));
        // A generic grant-delete operation must never lock out the last standing super admin.
        // A future explicit demotion workflow may implement a serialized replacement transfer.
        if ("SUPER_ADMIN".equals(role.getRoleName())) {
            throw new AccessDeniedException("Super administrator grants cannot be revoked here");
        }
        var user = usersDao.findById(grant.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        userRolesDao.deleteById(id);
        UUID actorId = RequestContext.getUserId();
        eventPublisher.publish(KafkaTopicConstants.AUTHENTICATION_EVENTS, user.getId().toString(),
                UserRoleRevokedEvent.builder().userId(user.getId()).username(user.getUsername())
                        .roleId(role.getId()).roleName(role.getRoleName())
                        .revokedBy(actorId == null ? null : actorId.toString())
                        .revokedAt(Instant.now()).build());
    }
}
