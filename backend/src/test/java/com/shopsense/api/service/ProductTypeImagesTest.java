package com.shopsense.api.service;

import com.shopsense.api.repository.ProductRepository;
import com.shopsense.api.repository.CategoryRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductTypeImagesTest {
    @Test void supportsMissingAndSinglePhotosWithoutInventingMore() {
        ProductRepository repo = mock(ProductRepository.class);
        CategoryRepository categories = mock(CategoryRepository.class);
        when(repo.findTypeImagesByCategory("gaming")).thenReturn(List.of(
            new Object[]{"Controllers", null},
            new Object[]{"Gaming Mice", "https://photo.example/mouse.jpg"},
            new Object[]{"Gaming Mice", "https://photo.example/mouse.jpg"}));
        var response = new ProductService(repo, categories).types("gaming");
        assertEquals(2, response.size());
        assertTrue(response.get(0).images().isEmpty());
        assertEquals(List.of("https://photo.example/mouse.jpg"), response.get(1).images());
        assertEquals(2L, response.get(1).productCount());
        verify(repo).findTypeImagesByCategory("gaming");
        verifyNoMoreInteractions(repo);
    }
}
