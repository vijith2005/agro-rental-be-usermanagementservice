package com.agroconnect.usermanagement.entity;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "user_management")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfile {

    @Id
    private String id;

    @Indexed(unique = true)
    private Long authUserId;

    @Indexed(unique = true)
    private String email;

    private String name;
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

