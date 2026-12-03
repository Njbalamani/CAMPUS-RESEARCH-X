package com.campusresearchx.crx.users;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "User administration and self-service profile management")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public Page<UserDtos.Summary> search(@RequestParam(required = false) String search,
                                         @PageableDefault(size = 20, sort = "email") Pageable pageable) {
        return userService.search(search, pageable);
    }

    @GetMapping("/me")
    public UserDtos.Summary me(Authentication authentication) {
        return userService.findByEmail(authentication.getName());
    }

    @PutMapping("/me")
    @Operation(summary = "Update the authenticated user's profile")
    public UserDtos.Summary updateProfile(@Valid @RequestBody UserDtos.ProfileUpdateRequest request,
                                          Authentication authentication) {
        return userService.updateProfile(authentication.getName(), request);
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public List<UserDtos.RoleSummary> roles() {
        return userService.roles();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public UserDtos.Summary findById(@PathVariable Long id) {
        return userService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public UserDtos.Summary create(@Valid @RequestBody UserDtos.CreateRequest request) {
        return userService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public UserDtos.Summary update(@PathVariable Long id, @Valid @RequestBody UserDtos.UpdateRequest request) {
        return userService.update(id, request);
    }

    @PutMapping("/{id}/roles")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public UserDtos.Summary assignRoles(@PathVariable Long id, @Valid @RequestBody UserDtos.RoleAssignmentRequest request) {
        return userService.assignRoles(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public void delete(@PathVariable Long id, Authentication authentication) {
        userService.delete(id, authentication.getName());
    }

    @PostMapping("/me/change-password")
    public void changePassword(@Valid @RequestBody UserDtos.PasswordChangeRequest request, Authentication authentication) {
        userService.changePassword(authentication.getName(), request);
    }
}
