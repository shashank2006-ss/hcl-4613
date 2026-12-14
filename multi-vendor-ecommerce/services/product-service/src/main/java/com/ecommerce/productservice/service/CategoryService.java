package com.ecommerce.productservice.service;

import com.ecommerce.productservice.dto.request.CategoryRequest;
import com.ecommerce.productservice.dto.response.CategoryResponse;
import com.ecommerce.productservice.entity.Category;
import com.ecommerce.productservice.exception.ApiException;
import com.ecommerce.productservice.repository.CategoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String normalizedSlug = request.slug().trim().toLowerCase();
        if (categoryRepository.existsBySlug(normalizedSlug)) {
            throw new ApiException(HttpStatus.CONFLICT, "Category slug already exists");
        }

        Category category = new Category();
        applyFields(category, request, normalizedSlug);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found"));

        if (request.parentId() != null && request.parentId().equals(id)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A category cannot be its own parent");
        }

        String normalizedSlug = request.slug().trim().toLowerCase();
        if (!category.getSlug().equals(normalizedSlug) && categoryRepository.existsBySlug(normalizedSlug)) {
            throw new ApiException(HttpStatus.CONFLICT, "Category slug already exists");
        }

        applyFields(category, request, normalizedSlug);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public void deactivateCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found"));
        category.setActive(false);
        categoryRepository.save(category);
    }

    private void applyFields(Category category, CategoryRequest request, String normalizedSlug) {
        category.setName(request.name().trim());
        category.setSlug(normalizedSlug);
        if (request.parentId() != null) {
            Category parent = categoryRepository.findById(request.parentId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Parent category not found"));
            category.setParent(parent);
        } else {
            category.setParent(null);
        }
        if (request.active() != null) {
            category.setActive(request.active());
        }
    }
}