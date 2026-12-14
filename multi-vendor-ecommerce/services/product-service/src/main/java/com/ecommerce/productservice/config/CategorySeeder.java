package com.ecommerce.productservice.config;

import com.ecommerce.productservice.entity.Category;
import com.ecommerce.productservice.repository.CategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CategorySeeder implements CommandLineRunner {

    private final CategoryRepository categoryRepository;

    public CategorySeeder(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Category electronics = saveIfMissing("Electronics", "electronics", null);
        saveIfMissing("Audio & Headphones", "audio-headphones", electronics);
        saveIfMissing("Fashion & Apparel", "fashion-apparel", null);
        saveIfMissing("Home & Kitchen", "home-kitchen", null);
    }

    private Category saveIfMissing(String name, String slug, Category parent) {
        return categoryRepository.findBySlug(slug)
                .orElseGet(() -> categoryRepository.save(new Category(name, slug, parent)));
    }
}