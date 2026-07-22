package com.mbevents._mb_events.service.category;

import com.mbevents._mb_events.dto.request.category.CreateCategoryRequest;
import com.mbevents._mb_events.dto.request.category.UpdateCategoryRequest;
import com.mbevents._mb_events.dto.response.category.CategoryResponse;
import com.mbevents._mb_events.entity.Category;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.mapper.CategoryMapper;
import com.mbevents._mb_events.repository.CategoryRepository;
import com.mbevents._mb_events.repository.EventRepository;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.service.admin.AdminService;
import com.mbevents._mb_events.util.SlugGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final EventRepository eventRepository;
    private final CategoryMapper categoryMapper;
    private final SlugGenerator slugGenerator;
    private final AdminService adminService;
    private final OwnershipGuard ownershipGuard;

    public List<CategoryResponse> getAll() {
        return categoryRepository.findAll().stream()
                .map(category -> categoryMapper.toResponse(category, eventRepository.countByCategoryId(category.getId())))
                .toList();
    }

    public CategoryResponse getById(UUID id) {
        Category category = findCategoryOrThrow(id);
        return categoryMapper.toResponse(category, eventRepository.countByCategoryId(id));
    }

    @Transactional
    public CategoryResponse create(CreateCategoryRequest request) {
        String slug = StringUtils.hasText(request.getSlug())
                ? slugGenerator.uniqueSlug(request.getSlug(), categoryRepository::existsBySlug)
                : slugGenerator.uniqueSlug(request.getName(), categoryRepository::existsBySlug);

        Category category = Category.builder()
                .name(request.getName())
                .slug(slug)
                .icon(request.getIcon())
                .description(request.getDescription())
                .build();
        category = categoryRepository.save(category);
        adminService.log(ownershipGuard.currentUserEntity(), "CATEGORY_CREATED", "Category",
                category.getId().toString(), Map.of("name", category.getName(), "slug", category.getSlug()));
        return categoryMapper.toResponse(category, 0L);
    }

    @Transactional
    public CategoryResponse update(UUID id, UpdateCategoryRequest request) {
        Category category = findCategoryOrThrow(id);
        if (request.getName() != null) {
            category.setName(request.getName());
        }
        if (StringUtils.hasText(request.getSlug()) && !request.getSlug().equals(category.getSlug())) {
            String currentSlug = category.getSlug();
            category.setSlug(slugGenerator.uniqueSlug(request.getSlug(),
                    candidate -> !candidate.equals(currentSlug) && categoryRepository.existsBySlug(candidate)));
        }
        if (request.getIcon() != null) {
            category.setIcon(request.getIcon());
        }
        if (request.getDescription() != null) {
            category.setDescription(request.getDescription());
        }
        category = categoryRepository.save(category);
        adminService.log(ownershipGuard.currentUserEntity(), "CATEGORY_UPDATED", "Category",
                category.getId().toString(), Map.of("name", category.getName(), "slug", category.getSlug()));
        return categoryMapper.toResponse(category, eventRepository.countByCategoryId(id));
    }

    @Transactional
    public void delete(UUID id) {
        Category category = findCategoryOrThrow(id);
        adminService.log(ownershipGuard.currentUserEntity(), "CATEGORY_DELETED", "Category",
                category.getId().toString(), Map.of("name", category.getName(), "slug", category.getSlug()));
        categoryRepository.delete(category);
    }

    private Category findCategoryOrThrow(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }
}
