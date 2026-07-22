package com.mbevents._mb_events.service.organization;

import com.mbevents._mb_events.entity.Organization;
import com.mbevents._mb_events.repository.OrganizationRepository;
import com.mbevents._mb_events.util.SlugGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final SlugGenerator slugGenerator;

    @Transactional
    public Organization create(String name) {
        String trimmed = name.trim();
        Organization organization = Organization.builder()
                .name(trimmed)
                .slug(slugGenerator.uniqueSlug(trimmed, organizationRepository::existsBySlug))
                .build();
        return organizationRepository.save(organization);
    }

    @Transactional
    public Organization resolveOrCreate(String name) {
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("Organization name required");
        }
        String trimmed = name.trim();
        return organizationRepository.findByNameIgnoreCase(trimmed)
                .orElseGet(() -> create(trimmed));
    }
}
