package com.agroconnect.usermanagement.repository;

import com.agroconnect.usermanagement.entity.UserProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface UserProfileRepository extends MongoRepository<UserProfile, String> {

    Optional<UserProfile> findByAuthUserId(Long authUserId);

    Optional<UserProfile> findByEmail(String email);

    List<UserProfile> findAllByAuthUserId(Long authUserId);

    List<UserProfile> findAllByEmail(String email);

    boolean existsByAuthUserId(Long authUserId);
}
