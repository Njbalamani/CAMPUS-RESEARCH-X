package com.campusresearchx.crx.users;

import com.campusresearchx.crx.common.DomainEnums.AppRole;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class UserDtos {

    private UserDtos() {
    }

    public record Summary(Long id, String email, String fullName, List<String> roles, boolean enabled, boolean locked, Instant lastLoginAt) {
    }

    public record RoleSummary(String name, String description) {
    }

    public record CreateRequest(@NotBlank @Email String email,
                                @NotBlank @Size(min = 8, max = 100) String password,
                                @NotBlank String fullName,
                                List<AppRole> roles) {
    }

    public record UpdateRequest(@NotBlank String fullName, boolean enabled, boolean locked) {
    }

    public record RoleAssignmentRequest(List<AppRole> roles) {
    }

    public record ProfileUpdateRequest(@NotBlank @Size(max = 150) String fullName) {
    }

    public record PasswordChangeRequest(@NotBlank String currentPassword, @NotBlank @Size(min = 8) String newPassword) {
    }

    public static Summary from(User user) {
        List<String> roles = user.roles.stream().map(role -> role.name.name()).sorted().toList();
        return new Summary(user.id, user.email, user.fullName, roles, user.enabled, user.locked, user.lastLoginAt);
    }
}
