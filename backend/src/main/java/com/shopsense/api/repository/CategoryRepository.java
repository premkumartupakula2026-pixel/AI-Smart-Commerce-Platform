package com.shopsense.api.repository;

import com.shopsense.api.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
    Optional<Category> findBySlug(String slug);
    @org.springframework.data.jpa.repository.Query("select distinct p.category from Product p where p.archived = false")
    java.util.List<Category> findActiveCatalogCategories();
}

