package com.example.demo2.services;

import com.example.demo2.dto.ProductRequest;
import com.example.demo2.dto.ProductResponse;
import com.example.demo2.entities.Product;
import com.example.demo2.exceptions.ResourceNotFoundException;
import com.example.demo2.repositories.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private Product sampleProduct;
    private ProductRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .id(1L)
                .name("Wireless Mouse")
                .description("Ergonomic wireless mouse")
                .category("Electronics")
                .price(new BigDecimal("29.99"))
                .stockQuantity(50)
                .createdAt(LocalDateTime.now())
                .build();

        sampleRequest = new ProductRequest();
        sampleRequest.setName("Wireless Mouse");
        sampleRequest.setDescription("Ergonomic wireless mouse");
        sampleRequest.setCategory("Electronics");
        sampleRequest.setPrice(new BigDecimal("29.99"));
        sampleRequest.setStockQuantity(50);
    }

    @Test
    void createProduct_savesAndReturnsMappedResponse() {
        when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

        ProductResponse response = productService.createProduct(sampleRequest);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("Wireless Mouse");
        assertThat(response.getPrice()).isEqualByComparingTo("29.99");
        assertThat(response.getStockQuantity()).isEqualTo(50);
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    void updateProduct_whenProductExists_updatesAndReturnsResponse() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

        sampleRequest.setName("Updated Mouse");
        ProductResponse response = productService.updateProduct(1L, sampleRequest);

        assertThat(response).isNotNull();
        verify(productRepository, times(1)).findById(1L);
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    void updateProduct_whenProductDoesNotExist_throwsResourceNotFoundException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProduct(99L, sampleRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void getAllProducts_returnsMappedListOfResponses() {
        when(productRepository.findAll()).thenReturn(List.of(sampleProduct));

        List<ProductResponse> responses = productService.getAllProducts();

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getName()).isEqualTo("Wireless Mouse");
    }

    @Test
    void getAllProducts_whenNoProducts_returnsEmptyList() {
        when(productRepository.findAll()).thenReturn(List.of());

        List<ProductResponse> responses = productService.getAllProducts();

        assertThat(responses).isEmpty();
    }

    @Test
    void getProductById_whenProductExists_returnsResponse() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        ProductResponse response = productService.getProductById(1L);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("Wireless Mouse");
    }

    @Test
    void getProductById_whenProductDoesNotExist_throwsResourceNotFoundException() {
        when(productRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(42L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void deleteProduct_whenProductExists_deletesSuccessfully() {
        when(productRepository.existsById(1L)).thenReturn(true);

        productService.deleteProduct(1L);

        verify(productRepository, times(1)).deleteById(1L);
    }

    @Test
    void deleteProduct_whenProductDoesNotExist_throwsResourceNotFoundException() {
        when(productRepository.existsById(77L)).thenReturn(false);

        assertThatThrownBy(() -> productService.deleteProduct(77L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("77");

        verify(productRepository, never()).deleteById(any());
    }
}
