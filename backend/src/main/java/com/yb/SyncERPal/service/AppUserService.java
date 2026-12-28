package com.yb.SyncERPal.service;

import com.yb.SyncERPal.model.AppUser;
import com.yb.SyncERPal.model.CreateUserRequest;
import com.yb.SyncERPal.model.PageResponse;
import com.yb.SyncERPal.model.UserRole;
import com.yb.SyncERPal.repository.AppUserRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AppUserService {

    private static final Logger logger =
            LoggerFactory.getLogger(AppUserService.class);

    private final AppUserRepository appUserRepository;
    private final AuditLogService auditLogService;
    private final PasswordEncoder passwordEncoder;

    public AppUserService(
            AppUserRepository appUserRepository,
            AuditLogService auditLogService,
            PasswordEncoder passwordEncoder
    ) {
        this.appUserRepository = appUserRepository;
        this.auditLogService = auditLogService;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean isFirstUserSetupRequired() {
        return appUserRepository.countUsers() == 0;
    }

    public List<AppUser> getAllUsers() {
        return appUserRepository.findAll();
    }

    private void validateUser(AppUser appUser) {
        if (appUser.getUsername() == null || appUser.getUsername().isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }

        if (appUser.getRole() == null) {
            throw new IllegalArgumentException("User role is required.");
        }
    }

    private void validateCreateUserRequest(CreateUserRequest request, boolean isFirstUser) {
        if (request.getUsername() == null || request.getUsername().isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }

        if (request.getRole() == null) {
            throw new IllegalArgumentException("User role is required.");
        }

        if (isFirstUser && request.getRole() != UserRole.ADMIN) {
            throw new IllegalArgumentException("First user must be an ADMIN.");
        }

        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password is required.");
        }

        if (request.getPassword().length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
    }

    @Transactional
    public AppUser createUser(CreateUserRequest request, String performedBy) {
        boolean isFirstUser = appUserRepository.countUsers() == 0;

        if (!isFirstUser) {
            requireAdmin(performedBy);
        }

        validateCreateUserRequest(request, isFirstUser);

        if (appUserRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already exists.");
        }

        AppUser appUser = new AppUser(request.getUsername(), request.getRole());
        appUser.setPasswordHash(passwordEncoder.encode(request.getPassword()));

        AppUser savedUser = appUserRepository.save(appUser);

        auditLogService.createAuditLog(
                "CREATE_USER",
                "USER",
                savedUser.getId(),
                "Created user: " + savedUser.getUsername() + " with role " + savedUser.getRole(),
                performedBy
        );

        logger.info(
                "User created: id={}, username={}, role={}, by={}",
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getRole(),
                performedBy
        );

        return savedUser;
    }

    public AppUser getUserByUsername(String username) {
        return appUserRepository.findByUsername(username);
    }

    public void requireManagerOrAdmin(String username) {
        AppUser appUser = getUserByUsername(username);

        if (appUser == null) {
            throw new IllegalArgumentException("User does not exist.");
        }

        if (appUser.getRole() != UserRole.ADMIN && appUser.getRole() != UserRole.MANAGER) {
            throw new IllegalStateException("Only ADMIN or MANAGER users can perform this action.");
        }
    }

    public void requireAdmin(String username) {
        AppUser appUser = getUserByUsername(username);

        if (appUser == null) {
            throw new IllegalArgumentException("User does not exist.");
        }

        if (appUser.getRole() != UserRole.ADMIN) {
            throw new IllegalStateException("Only ADMIN users can perform this action.");
        }
    }

    public void requireExistingUser(String username) {
        AppUser appUser = getUserByUsername(username);

        if (appUser == null) {
            throw new IllegalArgumentException("User does not exist.");
        }
    }

    @Transactional
    public AppUser updateUserRole(Long id, UserRole role, String performedBy) {
        requireAdmin(performedBy);

        if (role == null) {
            throw new IllegalArgumentException("User role is required.");
        }

        AppUser appUser = appUserRepository.findById(id);

        if (appUser == null) {
            return null;
        }

        UserRole oldRole = appUser.getRole();

        if (oldRole == UserRole.ADMIN && role != UserRole.ADMIN) {
            long adminCount = appUserRepository.countByRole(UserRole.ADMIN);

            if (adminCount <= 1) {
                throw new IllegalStateException("At least one ADMIN user is required.");
            }
        }

        appUser.setRole(role);

        AppUser updatedUser = appUserRepository.save(appUser);

        auditLogService.createAuditLog(
                "UPDATE_USER_ROLE",
                "USER",
                updatedUser.getId(),
                "Updated user role: " + updatedUser.getUsername() + " from " + oldRole + " to " + updatedUser.getRole(),
                performedBy
        );

        logger.info(
                "User role updated: id={}, username={}, role={}, by={}",
                updatedUser.getId(),
                updatedUser.getUsername(),
                updatedUser.getRole(),
                performedBy
        );

        return updatedUser;
    }

    @Transactional
    public AppUser deleteUser(Long id, String performedBy) {
        requireAdmin(performedBy);

        AppUser appUser = appUserRepository.findById(id);

        if (appUser == null) {
            return null;
        }

        if (appUser.getUsername().equals(performedBy)) {
            throw new IllegalStateException("You cannot delete your own user account.");
        }

        if (appUser.getRole() == UserRole.ADMIN) {
            long adminCount = appUserRepository.countByRole(UserRole.ADMIN);

            if (adminCount <= 1) {
                throw new IllegalStateException("At least one ADMIN user is required.");
            }
        }

        appUserRepository.delete(appUser);

        auditLogService.createAuditLog(
                "DELETE_USER",
                "USER",
                appUser.getId(),
                "Deleted user: " + appUser.getUsername() + " with role " + appUser.getRole(),
                performedBy
        );

        logger.info(
                "User deleted: id={}, username={}, by={}",
                appUser.getId(),
                appUser.getUsername(),
                performedBy
        );

        return appUser;
    }

    private String validateUserSortField(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return "username";
        }

        return switch (sortBy) {
            case "id", "username", "role" -> sortBy;
            default -> "username";
        };
    }

    public PageResponse<AppUser> getPagedUsers(
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        String safeSortBy = validateUserSortField(sortBy);

        Sort.Direction sortDirection =
                "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;

        PageRequest pageRequest = PageRequest.of(
                Math.max(page, 0),
                Math.max(size, 1),
                Sort.by(sortDirection, safeSortBy)
        );

        Page<AppUser> userPage = appUserRepository.findAll(pageRequest);

        return new PageResponse<>(
                userPage.getContent(),
                userPage.getNumber(),
                userPage.getSize(),
                userPage.getTotalElements(),
                userPage.getTotalPages(),
                userPage.isLast()
        );
    }
}
