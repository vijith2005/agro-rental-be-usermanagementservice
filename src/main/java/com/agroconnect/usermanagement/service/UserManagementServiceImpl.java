package com.agroconnect.usermanagement.service;

import com.agroconnect.usermanagement.dto.PageResponse;
import com.agroconnect.usermanagement.dto.SyncUserProfileRequest;
import com.agroconnect.usermanagement.dto.UpdateMyProfileRequest;
import com.agroconnect.usermanagement.dto.UpdateUserStatusRequest;
import com.agroconnect.usermanagement.dto.UserProfileResponse;
import com.agroconnect.usermanagement.entity.UserProfile;
import com.agroconnect.usermanagement.entity.UserStatus;
import com.agroconnect.usermanagement.exception.ResourceConflictException;
import com.agroconnect.usermanagement.exception.ResourceNotFoundException;
import com.agroconnect.usermanagement.repository.UserProfileRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

@Service
public class UserManagementServiceImpl implements UserManagementService {

    private final UserProfileRepository userProfileRepository;
    private final MongoTemplate mongoTemplate;

    public UserManagementServiceImpl(UserProfileRepository userProfileRepository, MongoTemplate mongoTemplate) {
        this.userProfileRepository = userProfileRepository;
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public UserProfileResponse syncProfile(SyncUserProfileRequest request) {
        String normalizedEmail = request.getEmail().toLowerCase(Locale.ROOT).trim();
        Optional<UserProfile> byAuthUserId = findResolvedByAuthUserId(request.getAuthUserId());
        Optional<UserProfile> byEmail = findResolvedByEmail(normalizedEmail);

        UserProfile profile = byAuthUserId.orElseGet(() -> byEmail.orElseGet(UserProfile::new));
        if (profile.getId() == null) {
            profile.setCreatedAt(LocalDateTime.now());
            profile.setStatus(UserStatus.ACTIVE);
        } else if (byEmail.isPresent()) {
            UserProfile emailProfile = byEmail.get();
            if (!emailProfile.getId().equals(profile.getId())
                    && !Objects.equals(emailProfile.getAuthUserId(), request.getAuthUserId())) {
                throw new ResourceConflictException("Email already linked to another profile");
            }
        }

        profile.setAuthUserId(request.getAuthUserId());
        profile.setName(request.getName().trim());
        profile.setEmail(normalizedEmail);
        profile.setPhone(request.getPhone().trim());
        profile.setRole(request.getRole().trim().toUpperCase(Locale.ROOT));
        profile.setUpdatedAt(LocalDateTime.now());

        return toResponse(userProfileRepository.save(profile));
    }

    @Override
    public Optional<UserProfileResponse> getMyProfile(String email) {
        return findResolvedByEmail(normalizeEmail(email)).map(this::toResponse);
    }

    @Override
    public Optional<UserProfileResponse> getProfileByAuthUserId(Long authUserId) {
        return findResolvedByAuthUserId(authUserId).map(this::toResponse);
    }

    @Override
    public UserProfileResponse updateMyProfile(String email, UpdateMyProfileRequest request) {
        UserProfile profile = findResolvedByEmail(normalizeEmail(email))
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

        profile.setName(request.getName().trim());
        profile.setPhone(request.getPhone().trim());
        profile.setAddress(normalizeNullable(request.getAddress()));
        profile.setState(normalizeNullable(request.getState()));
        profile.setDistrict(normalizeNullable(request.getDistrict()));
        profile.setFarmSize(normalizeNullable(request.getFarmSize()));
        profile.setCrops(normalizeNullable(request.getCrops()));
        profile.setUpdatedAt(LocalDateTime.now());

        return toResponse(userProfileRepository.save(profile));
    }

    @Override
    public PageResponse<UserProfileResponse> listProfiles(String role, UserStatus status, String query, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? 10 : Math.min(size, 100);

        List<Criteria> criteria = new ArrayList<>();
        if (role != null && !role.isBlank()) {
            criteria.add(Criteria.where("role").is(role.trim().toUpperCase(Locale.ROOT)));
        }
        if (status != null) {
            criteria.add(Criteria.where("status").is(status));
        }
        if (query != null && !query.isBlank()) {
            String escaped = java.util.regex.Pattern.quote(query.trim());
            criteria.add(new Criteria().orOperator(
                    Criteria.where("name").regex(escaped, "i"),
                    Criteria.where("email").regex(escaped, "i"),
                    Criteria.where("phone").regex(escaped, "i")
            ));
        }

        Query mongoQuery = new Query();
        if (!criteria.isEmpty()) {
            mongoQuery.addCriteria(new Criteria().andOperator(criteria.toArray(Criteria[]::new)));
        }

        long total = mongoTemplate.count(mongoQuery, UserProfile.class);
        mongoQuery.with(PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "updatedAt")));
        List<UserProfileResponse> content = deduplicateProfiles(mongoTemplate.find(mongoQuery, UserProfile.class))
                .stream()
                .map(this::toResponse)
                .toList();

        int totalPages = (int) Math.ceil((double) total / safeSize);
        return new PageResponse<>(content, safePage, safeSize, total, totalPages);
    }

    @Override
    public UserProfileResponse updateUserStatus(Long authUserId, UpdateUserStatusRequest request) {
        UserProfile profile = findResolvedByAuthUserId(authUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));
        profile.setStatus(request.getStatus());
        profile.setUpdatedAt(LocalDateTime.now());
        return toResponse(userProfileRepository.save(profile));
    }

    @Override
    public void deleteByAuthUserId(Long authUserId) {
        List<UserProfile> profiles = userProfileRepository.findAllByAuthUserId(authUserId);
        if (profiles.isEmpty()) {
            throw new ResourceNotFoundException("Profile not found");
        }
        userProfileRepository.deleteAll(profiles);
    }

    private UserProfileResponse toResponse(UserProfile profile) {
        return new UserProfileResponse(
                profile.getId(),
                profile.getAuthUserId(),
                profile.getName(),
                profile.getEmail(),
                profile.getPhone(),
                profile.getRole(),
                profile.getStatus(),
                profile.getAddress(),
                profile.getState(),
                profile.getDistrict(),
                profile.getFarmSize(),
                profile.getCrops(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }

    private String normalizeNullable(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.toLowerCase(Locale.ROOT).trim();
    }

    private Optional<UserProfile> findResolvedByAuthUserId(Long authUserId) {
        return resolveDuplicates(userProfileRepository.findAllByAuthUserId(authUserId));
    }

    private Optional<UserProfile> findResolvedByEmail(String email) {
        return resolveDuplicates(userProfileRepository.findAllByEmail(email));
    }

    private Optional<UserProfile> resolveDuplicates(List<UserProfile> profiles) {
        if (profiles == null || profiles.isEmpty()) {
            return Optional.empty();
        }

        UserProfile canonical = pickCanonicalProfile(profiles);
        List<UserProfile> duplicates = profiles.stream()
                .filter(profile -> !Objects.equals(profile.getId(), canonical.getId()))
                .toList();

        if (!duplicates.isEmpty()) {
            mergeIntoCanonical(canonical, duplicates);
            userProfileRepository.save(canonical);
            userProfileRepository.deleteAll(duplicates);
        }

        return Optional.of(canonical);
    }

    private List<UserProfile> deduplicateProfiles(List<UserProfile> profiles) {
        Map<String, UserProfile> deduped = new LinkedHashMap<>();
        for (UserProfile profile : profiles) {
            String key = profileKey(profile);
            deduped.merge(key, profile, this::preferMoreRecent);
        }
        return new ArrayList<>(deduped.values());
    }

    private UserProfile pickCanonicalProfile(List<UserProfile> profiles) {
        return profiles.stream()
                .max(
                        Comparator.comparing(UserProfile::getUpdatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                                .thenComparing(UserProfile::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                                .thenComparing(UserProfile::getId, Comparator.nullsLast(Comparator.naturalOrder()))
                )
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));
    }

    private void mergeIntoCanonical(UserProfile canonical, List<UserProfile> duplicates) {
        for (UserProfile duplicate : duplicates) {
            if (canonical.getAuthUserId() == null) {
                canonical.setAuthUserId(duplicate.getAuthUserId());
            }
            if (canonical.getEmail() == null) {
                canonical.setEmail(duplicate.getEmail());
            }
            if (canonical.getName() == null) {
                canonical.setName(duplicate.getName());
            }
            if (canonical.getPhone() == null) {
                canonical.setPhone(duplicate.getPhone());
            }
            if (canonical.getRole() == null) {
                canonical.setRole(duplicate.getRole());
            }
            if (canonical.getStatus() == null) {
                canonical.setStatus(duplicate.getStatus());
            }
            if (canonical.getAddress() == null) {
                canonical.setAddress(duplicate.getAddress());
            }
            if (canonical.getState() == null) {
                canonical.setState(duplicate.getState());
            }
            if (canonical.getDistrict() == null) {
                canonical.setDistrict(duplicate.getDistrict());
            }
            if (canonical.getFarmSize() == null) {
                canonical.setFarmSize(duplicate.getFarmSize());
            }
            if (canonical.getCrops() == null) {
                canonical.setCrops(duplicate.getCrops());
            }
            if (canonical.getCreatedAt() == null || (
                    duplicate.getCreatedAt() != null && duplicate.getCreatedAt().isBefore(canonical.getCreatedAt())
            )) {
                canonical.setCreatedAt(duplicate.getCreatedAt());
            }
            if (canonical.getUpdatedAt() == null || (
                    duplicate.getUpdatedAt() != null && duplicate.getUpdatedAt().isAfter(canonical.getUpdatedAt())
            )) {
                canonical.setUpdatedAt(duplicate.getUpdatedAt());
            }
        }
    }

    private String profileKey(UserProfile profile) {
        if (profile.getAuthUserId() != null) {
            return "auth:" + profile.getAuthUserId();
        }
        if (profile.getEmail() != null && !profile.getEmail().isBlank()) {
            return "email:" + profile.getEmail().toLowerCase(Locale.ROOT).trim();
        }
        return "id:" + profile.getId();
    }

    private UserProfile preferMoreRecent(UserProfile first, UserProfile second) {
        Comparator<UserProfile> comparator = Comparator
                .comparing(UserProfile::getUpdatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(UserProfile::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(UserProfile::getId, Comparator.nullsLast(Comparator.naturalOrder()));

        return comparator.compare(first, second) >= 0 ? first : second;
    }
}
