package com.mbevents._mb_events.service.user;

import com.mbevents._mb_events.dto.request.user.UpdateProfileRequest;
import com.mbevents._mb_events.dto.request.user.UpdateUserRoleRequest;
import com.mbevents._mb_events.dto.request.user.UpdateUserStatusRequest;
import com.mbevents._mb_events.dto.request.user.UserSearchParams;
import com.mbevents._mb_events.dto.response.common.PageResponse;
import com.mbevents._mb_events.dto.response.user.UserResponse;
import com.mbevents._mb_events.entity.User;
import com.mbevents._mb_events.enums.UserRole;
import com.mbevents._mb_events.enums.UserStatus;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.exception.ValidationException;
import com.mbevents._mb_events.mapper.UserMapper;
import com.mbevents._mb_events.repository.RefreshTokenRepository;
import com.mbevents._mb_events.repository.UserRepository;
import com.mbevents._mb_events.service.organization.OrganizationService;
import com.mbevents._mb_events.util.PageableUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserMapper userMapper;
    private final OrganizationService organizationService;

    public PageResponse<UserResponse> search(UserSearchParams params) {
        Specification<User> spec = buildSpecification(params);
        Pageable pageable = PageableUtils.of(params.getPage(), params.getSize(), params.getSort(), "createdAt");
        Page<User> page = userRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(userMapper::toResponse));
    }

    public UserResponse getById(UUID id) {
        return userMapper.toResponse(findUserOrThrow(id));
    }

    @Transactional
    public UserResponse updateProfile(UUID id, UpdateProfileRequest request) {
        User user = findUserOrThrow(id);
        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        if (request.getOrganization() != null) {
            String organization = request.getOrganization().trim();
            if (!StringUtils.hasText(organization)) {
                if (user.getRole() == UserRole.ORGANIZER) {
                    throw new ValidationException(
                            "Organization is required for organizers", "ORGANIZATION_REQUIRED");
                }
                user.setOrganization(null);
                user.setOrganizationEntity(null);
            } else {
                var org = organizationService.resolveOrCreate(organization);
                user.setOrganization(org.getName());
                user.setOrganizationEntity(org);
                if (user.getRole() == null) {
                    user.setRole(UserRole.ORGANIZER);
                }
            }
        }
        if (request.getAvatarUrl() != null) {
            user.setAvatarUrl(request.getAvatarUrl().isBlank() ? null : request.getAvatarUrl());
        }
        user = userRepository.save(user);
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse updateStatus(UUID id, UpdateUserStatusRequest request) {
        User user = findUserOrThrow(id);
        user.setStatus(request.getStatus());
        user = userRepository.save(user);
        if (request.getStatus() == UserStatus.SUSPENDED) {
            refreshTokenRepository.revokeAllByUserId(id);
        }
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse updateRole(UUID id, UpdateUserRoleRequest request) {
        User user = findUserOrThrow(id);
        user.setRole(request.getRole());
        user = userRepository.save(user);
        return userMapper.toResponse(user);
    }

    @Transactional
    public void delete(UUID id) {
        User user = findUserOrThrow(id);
        userRepository.delete(user);
    }

    private User findUserOrThrow(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Specification<User> buildSpecification(UserSearchParams params) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(params.getQuery())) {
                String like = "%" + params.getQuery().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("email")), like),
                        cb.like(cb.lower(root.get("firstName")), like),
                        cb.like(cb.lower(root.get("lastName")), like)
                ));
            }
            if (params.getRole() != null) {
                predicates.add(cb.equal(root.get("role"), params.getRole()));
            }
            if (params.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), params.getStatus()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
