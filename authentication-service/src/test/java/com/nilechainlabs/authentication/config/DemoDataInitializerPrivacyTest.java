package com.nilechainlabs.authentication.config;

import com.nilechainlabs.authentication.model.roles;
import com.nilechainlabs.authentication.model.users;
import com.nilechainlabs.authentication.repository.roles_repository;
import com.nilechainlabs.authentication.repository.user_roles_repository;
import com.nilechainlabs.authentication.repository.users_repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class DemoDataInitializerPrivacyTest {

    @Test
    void provisioningHashesPasswordsWithoutWritingCredentialsToLogs(CapturedOutput output) {
        users_repository usersRepository = mock(users_repository.class);
        roles_repository rolesRepository = mock(roles_repository.class);
        user_roles_repository userRolesRepository = mock(user_roles_repository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(rolesRepository.findByRoleName("ADMIN"))
                .thenReturn(Optional.of(roles.builder().id(UUID.randomUUID()).roleName("ADMIN").build()));
        when(rolesRepository.findByRoleName("USER"))
                .thenReturn(Optional.of(roles.builder().id(UUID.randomUUID()).roleName("USER").build()));
        when(usersRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        when(usersRepository.existsByUsername(anyString())).thenReturn(false);
        when(usersRepository.save(any(users.class))).thenAnswer(invocation -> {
            users saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });
        when(userRolesRepository.findByUserId(any(UUID.class))).thenReturn(List.of());
        when(passwordEncoder.encode("Password123!")).thenReturn("encoded-password");

        new DemoDataInitializer(usersRepository, passwordEncoder, rolesRepository, userRolesRepository)
                .run(mock(ApplicationArguments.class));

        ArgumentCaptor<users> created = ArgumentCaptor.forClass(users.class);
        verify(usersRepository, times(2)).save(created.capture());
        assertThat(created.getAllValues()).allSatisfy(account -> {
            assertThat(account.getPasswordHash()).isEqualTo("encoded-password");
            assertThat(account.getForcePasswordChange()).isTrue();
        });
        assertThat(output.getAll()).contains("Demo account provisioned")
                .doesNotContain("Password123!", "encoded-password");
    }
}
