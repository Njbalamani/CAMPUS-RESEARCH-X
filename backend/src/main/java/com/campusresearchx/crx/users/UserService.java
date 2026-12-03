package com.campusresearchx.crx.users;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.common.BusinessRuleException;
import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DuplicateResourceException;
import com.campusresearchx.crx.common.ResourceNotFoundException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserService(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder, AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional
    public UserDtos.Summary create(UserDtos.CreateRequest request) {
        if (userRepository.existsByEmail(request.email().toLowerCase())) {
            throw new DuplicateResourceException("A user already exists with email " + request.email());
        }
        User user = new User();
        user.email = request.email().toLowerCase();
        user.passwordHash = passwordEncoder.encode(request.password());
        user.fullName = request.fullName();
        user.roles.addAll(resolveRoles(request.roles()));
        User saved = userRepository.save(user);
        auditService.log(AuditAction.CREATE, "User", saved.id, "Created user " + saved.email);
        return UserDtos.from(saved);
    }

    @Transactional
    public UserDtos.Summary update(Long id, UserDtos.UpdateRequest request) {
        User user = getEntity(id);
        user.fullName = request.fullName();
        user.enabled = request.enabled();
        user.locked = request.locked();
        auditService.log(AuditAction.UPDATE, "User", id, "Updated user " + user.email);
        return UserDtos.from(userRepository.save(user));
    }

    @Transactional
    public UserDtos.Summary assignRoles(Long id, UserDtos.RoleAssignmentRequest request) {
        User user = getEntity(id);
        user.roles.clear();
        user.roles.addAll(resolveRoles(request.roles()));
        auditService.log(AuditAction.UPDATE, "User", id, "Updated roles for " + user.email);
        return UserDtos.from(userRepository.save(user));
    }

    @Transactional
    public void delete(Long id, String currentEmail) {
        User user = getEntity(id);
        if (user.email.equalsIgnoreCase(currentEmail)) {
            throw new BusinessRuleException("You cannot delete your own account");
        }
        userRepository.delete(user);
        auditService.log(AuditAction.DELETE, "User", id, "Deleted user " + user.email);
    }

    @Transactional
    public UserDtos.Summary updateProfile(String email, UserDtos.ProfileUpdateRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.fullName = request.fullName();
        User saved = userRepository.save(user);
        auditService.log(AuditAction.UPDATE, "User", saved.id, "Updated profile for " + saved.email);
        return UserDtos.from(saved);
    }

    @Transactional
    public void changePassword(String email, UserDtos.PasswordChangeRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.passwordHash)) {
            throw new BusinessRuleException("Current password is incorrect");
        }
        user.passwordHash = passwordEncoder.encode(request.newPassword());
        userRepository.save(user);
        auditService.log(AuditAction.UPDATE, "User", user.id, "Changed password");
    }

    @Transactional
    public void recordLogin(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            user.lastLoginAt = Instant.now();
            userRepository.save(user);
        });
    }

    @Transactional(readOnly = true)
    public UserDtos.Summary findById(Long id) {
        return UserDtos.from(getEntity(id));
    }

    @Transactional(readOnly = true)
    public UserDtos.Summary findByEmail(String email) {
        return userRepository.findByEmail(email).map(UserDtos::from)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public Page<UserDtos.Summary> search(String search, Pageable pageable) {
        Specification<User> specification = (root, query, cb) -> {
            if (search == null || search.isBlank()) {
                return cb.conjunction();
            }
            String value = "%" + search.toLowerCase() + "%";
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.like(cb.lower(root.get("email")), value));
            predicates.add(cb.like(cb.lower(root.get("fullName")), value));
            return cb.or(predicates.toArray(Predicate[]::new));
        };
        return userRepository.findAll(specification, pageable).map(UserDtos::from);
    }

    @Transactional(readOnly = true)
    public List<UserDtos.RoleSummary> roles() {
        return roleRepository.findAll().stream()
                .map(role -> new UserDtos.RoleSummary(role.name.name(), role.description))
                .sorted((a, b) -> a.name().compareTo(b.name()))
                .toList();
    }

    public User getEntity(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    public List<Role> resolveRoles(List<AppRole> roles) {
        List<AppRole> selected = roles == null || roles.isEmpty() ? List.of(AppRole.FACULTY_RESEARCHER) : roles;
        return selected.stream().map(role -> roleRepository.findByName(role)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + role))).toList();
    }
}
