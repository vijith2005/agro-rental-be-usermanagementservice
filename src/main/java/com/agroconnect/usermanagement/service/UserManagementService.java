package com.agroconnect.usermanagement.service;

import com.agroconnect.usermanagement.dto.PageResponse;
import com.agroconnect.usermanagement.dto.SyncUserProfileRequest;
import com.agroconnect.usermanagement.dto.UpdateMyProfileRequest;
import com.agroconnect.usermanagement.dto.UpdateUserStatusRequest;
import com.agroconnect.usermanagement.dto.UserProfileResponse;
import com.agroconnect.usermanagement.entity.UserStatus;
import java.util.Optional;

public interface UserManagementService {

    UserProfileResponse syncProfile(SyncUserProfileRequest request);

    Optional<UserProfileResponse> getMyProfile(String email);

    Optional<UserProfileResponse> getProfileByAuthUserId(Long authUserId);

    UserProfileResponse updateMyProfile(String email, UpdateMyProfileRequest request);

    PageResponse<UserProfileResponse> listProfiles(String role, UserStatus status, String query, int page, int size);

    UserProfileResponse updateUserStatus(Long authUserId, UpdateUserStatusRequest request);

    void deleteByAuthUserId(Long authUserId);
}
