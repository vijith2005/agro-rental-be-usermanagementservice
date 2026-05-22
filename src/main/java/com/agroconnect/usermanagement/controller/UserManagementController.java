package com.agroconnect.usermanagement.controller;

import com.agroconnect.usermanagement.dto.PageResponse;
import com.agroconnect.usermanagement.dto.SyncUserProfileRequest;
import com.agroconnect.usermanagement.dto.UpdateMyProfileRequest;
import com.agroconnect.usermanagement.dto.UpdateUserStatusRequest;
import com.agroconnect.usermanagement.dto.UserProfileResponse;
import com.agroconnect.usermanagement.entity.UserStatus;
import com.agroconnect.usermanagement.exception.ResourceNotFoundException;
import com.agroconnect.usermanagement.service.UserManagementService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/user-management")
public class UserManagementController {

    private final UserManagementService userManagementService;

    public UserManagementController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @PostMapping("/profiles/sync")
    public ResponseEntity<UserProfileResponse> syncProfile(@Valid @RequestBody SyncUserProfileRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userManagementService.syncProfile(request));
    }

    @GetMapping("/profiles/me")
    public ResponseEntity<UserProfileResponse> getMyProfile(Authentication authentication) {
        return ResponseEntity.ok(userManagementService.getMyProfile(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found")));
    }

    @PutMapping("/profiles/me")
    public ResponseEntity<UserProfileResponse> updateMyProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateMyProfileRequest request
    ) {
        return ResponseEntity.ok(userManagementService.updateMyProfile(authentication.getName(), request));
    }

    @GetMapping("/profiles/{authUserId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserProfileResponse> getByAuthUserId(@PathVariable Long authUserId) {
        return ResponseEntity.ok(userManagementService.getProfileByAuthUserId(authUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found")));
    }

    @GetMapping("/profiles")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponse<UserProfileResponse>> listProfiles(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(userManagementService.listProfiles(role, status, q, page, size));
    }

    @PatchMapping("/profiles/{authUserId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserProfileResponse> updateStatus(
            @PathVariable Long authUserId,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        return ResponseEntity.ok(userManagementService.updateUserStatus(authUserId, request));
    }

    @DeleteMapping("/profiles/{authUserId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> deleteByAuthUserId(@PathVariable Long authUserId) {
        userManagementService.deleteByAuthUserId(authUserId);
        return ResponseEntity.ok(Map.of("message", "Profile deleted successfully"));
    }
}
