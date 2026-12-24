package com.shopsense.api.service;

import com.shopsense.api.dto.ProductDtos.*;
import com.shopsense.api.entity.Category;
import com.shopsense.api.entity.Product;
import com.shopsense.api.repository.CategoryRepository;
import com.shopsense.api.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    public ProductService(ProductRepository products, CategoryRepository categories) { this.products = products; this.categories = categories; }

    @Transactional(readOnly = true)
    public Page<ProductResponse> search(String search, String category, String productType, String brand, BigDecimal minPrice, BigDecimal maxPrice, BigDecimal minRating, boolean inStock, boolean outOfStock, Pageable pageable) {
        Specification<Product> specification = (root, query, cb) -> cb.isFalse(root.get("archived"));
        if (search != null && !search.isBlank()) {
            String[] terms = search.trim().toLowerCase().split("\\s+");
            for (String token : terms) {
                if (token.length() < 2) continue;
                String term = "%" + token + "%";
                specification = specification.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("name")), term),
                    cb.like(cb.lower(root.get("brand")), term),
                    cb.like(cb.lower(root.get("description")), term),
                    cb.like(cb.lower(root.get("shortDescription")), term),
                    cb.like(cb.lower(root.get("tags")), term),
                    cb.like(cb.lower(root.get("material")), term),
                    cb.like(cb.lower(root.get("color")), term),
                    cb.like(cb.lower(root.get("productType")), term),
                    cb.like(cb.lower(root.get("sku")), term),
                    cb.like(cb.lower(root.join("category").get("name")), term),
                    cb.like(cb.lower(root.join("category").get("slug")), term)
                ));
            }
        }
        if (category != null && !category.isBlank()) specification = specification.and((root, query, cb) -> cb.equal(cb.lower(root.join("category").get("slug")), category.trim().toLowerCase()));
        if (productType != null && !productType.isBlank()) specification = specification.and((root, query, cb) -> cb.equal(cb.lower(root.get("productType")), productType.trim().toLowerCase().replace('-', ' ')));
        if (brand != null && !brand.isBlank()) specification = specification.and((root, query, cb) -> cb.equal(cb.lower(root.get("brand")), brand.trim().toLowerCase()));
        if (minPrice != null) specification = specification.and((root, query, cb) -> cb.greaterThanOrEqualTo(cb.coalesce(root.get("discountPrice"), root.get("price")), minPrice));
        if (maxPrice != null) specification = specification.and((root, query, cb) -> cb.lessThanOrEqualTo(cb.coalesce(root.get("discountPrice"), root.get("price")), maxPrice));
        if (minRating != null) specification = specification.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("rating"), minRating));
        if (inStock && !outOfStock) specification = specification.and((root, query, cb) -> cb.greaterThan(root.get("stock"), 0));
        if (outOfStock && !inStock) specification = specification.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("stock"), 0));
        return products.findAll(specification, pageable).map(this::toResponse);
    }
    @Transactional(readOnly = true)
    public Page<ProductResponse> search(String search, String category, String brand, BigDecimal minPrice, BigDecimal maxPrice, BigDecimal minRating, boolean inStock, boolean outOfStock, Pageable pageable) {
        return search(search, category, null, brand, minPrice, maxPrice, minRating, inStock, outOfStock, pageable);
    }
    @Transactional(readOnly = true)
    public ProductResponse findById(UUID id) { return toResponse(products.findById(id).filter(p -> !p.isArchived()).orElseThrow(() -> notFound("Product not found"))); }
    @Transactional(readOnly = true)
    public ProductResponse findBySlug(String slug) { return toResponse(products.findFirstBySlugAndArchivedFalseOrderByIdAsc(slug).orElseThrow(() -> notFound("Product not found"))); }
    @Transactional(readOnly = true)
    public ProductResponse findExactByName(String name) {
        if (name == null || name.isBlank()) return null;
        return search(name.trim(), null, null, null, null, null, null, false, false, PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "name")))
            .getContent().stream()
            .filter(product -> product.name().equalsIgnoreCase(name.trim()))
            .findFirst()
            .orElse(null);
    }
    @Transactional(readOnly = true)
    public List<ProductResponse> photographed() { return products.findPhotographed(PageRequest.of(0, 12)).stream().map(this::toResponse).toList(); }
    public List<String> brands() { return products.findDistinctBrands(); }
    @Transactional(readOnly = true)
    public List<String> brands(String category, String productType) {
        String normalizedType = productType == null || productType.isBlank() ? null : productType.trim().toLowerCase().replace('-', ' ');
        return products.findDistinctBrandsByCategoryAndType(category, normalizedType);
    }
    @Transactional(readOnly = true)
    public List<TypeResponse> types(String category) {
        // One projection query; no per-product-type queries or fabricated preview photos.
        Map<String, List<Object[]>> byType = products.findTypeImagesByCategory(category).stream()
            .collect(java.util.stream.Collectors.groupingBy(row -> (String) row[0], java.util.TreeMap::new, java.util.stream.Collectors.toList()));
        return byType.entrySet().stream().map(entry -> {
            List<String> images = entry.getValue().stream().map(row -> (String) row[1])
                .filter(image -> image != null && !image.isBlank()).distinct().limit(3).toList();
            return new TypeResponse(entry.getKey(), entry.getValue().size(), images);
        }).toList();
    }

    public ProductResponse create(ProductCreateRequest request) { Product product = new Product(); apply(product, request); return toResponse(products.save(product)); }
    public ProductResponse update(UUID id, ProductUpdateRequest request) { Product product = products.findById(id).filter(p -> !p.isArchived()).orElseThrow(() -> notFound("Product not found")); apply(product, request); return toResponse(products.save(product)); }
    @Transactional
    public void delete(UUID id) { Product p = products.findById(id).filter(item -> !item.isArchived()).orElseThrow(() -> notFound("Product not found")); p.setArchived(true); products.save(p); }
    private void apply(Product product, ProductCreateRequest request) { product.setName(request.name()); product.setSlug(request.slug()); product.setBrand(request.brand()); product.setDescription(request.description()); product.setShortDescription(request.shortDescription()); product.setPrice(request.price()); product.setDiscountPrice(request.discountPrice()); product.setCategory(category(request.categoryId())); product.setProductType(request.productType()); product.setSku(request.sku()); product.setStock(request.stock()); product.setMaterial(request.material()); product.setColor(request.color()); product.setTags(request.tags()); product.setImageUrl(request.imageUrl()); }
    private void apply(Product product, ProductUpdateRequest request) { product.setName(request.name()); product.setDescription(request.description()); product.setShortDescription(request.shortDescription()); product.setPrice(request.price()); product.setDiscountPrice(request.discountPrice()); product.setCategory(category(request.categoryId())); product.setProductType(request.productType()); product.setStock(request.stock()); product.setMaterial(request.material()); product.setColor(request.color()); product.setTags(request.tags()); product.setImageUrl(request.imageUrl()); }
    private Category category(UUID id) { return categories.findById(id).orElseThrow(() -> notFound("Category not found")); }
    private ProductResponse toResponse(Product p) { return new ProductResponse(p.getId(), p.getName(), p.getSlug(), p.getBrand(), p.getDescription(), p.getShortDescription(), p.getPrice(), p.getDiscountPrice(), p.getCategory().getId(), p.getCategory().getName(), p.getProductType(), p.getRating(), p.getReviewCount(), p.getSku(), p.getStock(), p.getMaterial(), p.getColor(), p.getTags(), p.getImageUrl()); }
    private ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }
    public record TypeResponse(String name, long productCount, List<String> images) {}
}

