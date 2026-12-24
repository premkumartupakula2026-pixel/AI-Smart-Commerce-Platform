package com.shopsense.api.repository;

import com.shopsense.api.entity.Category;
import com.shopsense.api.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.archived = false and p.id in :ids order by p.id")
    List<Product> lockForCheckout(List<UUID> ids);
    Optional<Product> findFirstBySlugOrderByIdAsc(String slug);
    Optional<Product> findFirstBySlugAndArchivedFalseOrderByIdAsc(String slug);
    @Query("select p from Product p where p.archived = false and p.imageUrl is not null and p.imageUrl <> '' and (p.tags is null or p.tags not like '%illustrative-image%') order by p.name, p.id")
    List<Product> findPhotographed(org.springframework.data.domain.Pageable pageable);
    Optional<Product> findBySku(String sku);
    Optional<Product> findFirstByNameIgnoreCase(String name);
    List<Product> findByCategory(Category category);
    @Query("select distinct p.brand from Product p where p.archived = false order by p.brand asc")
    List<String> findDistinctBrands();
    @Query("select p.productType, p.imageUrl from Product p where p.archived = false and lower(p.category.slug) = lower(:category) order by p.productType, p.slug")
    List<Object[]> findTypeImagesByCategory(String category);
    @Query("select distinct p.brand from Product p where p.archived = false and lower(p.category.slug) = lower(:category) and (:productType is null or lower(p.productType) = lower(:productType)) order by p.brand asc")
    List<String> findDistinctBrandsByCategoryAndType(String category, String productType);
    @Query("select p.productType, count(p), min(p.imageUrl) from Product p where p.archived = false and lower(p.category.slug) = lower(:category) group by p.productType order by p.productType asc")
    List<Object[]> findTypesByCategory(String category);
    List<Product> findTop3ByCategory_SlugIgnoreCaseAndProductTypeIgnoreCase(String category, String productType);
    List<Product> findAllByCategory_SlugIgnoreCaseAndProductTypeIgnoreCase(String category, String productType);
}

