package com.agroconnect.usermanagement.dto;

import com.agroconnect.usermanagement.entity.UserStatus;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserProfileResponse {
    private String id;
    private Long authUserId;
    private String name;
    private String email;
    private String phone;
    private String role;
    private UserStatus status;
    private String address;
    private String state;
    private String district;
    private String farmSize;
    private String crops;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

