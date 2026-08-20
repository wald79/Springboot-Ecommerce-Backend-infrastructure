package com.example.demo2.services;

import com.example.demo2.dto.OrderItemRequest;
import com.example.demo2.dto.OrderRequest;
import com.example.demo2.entities.Order;
import com.example.demo2.entities.Product;
import com.example.demo2.exceptions.InsufficientStockException;
import com.example.demo2.exceptions.ResourceNotFoundException;
import com.example.demo2.repositories.OrderRepository;
import com.example.demo2.repositories.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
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
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private OrderService orderService;

    private Product sampleProduct;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .id(1L)
                .name("Wireless Mouse")
                .price(new BigDecimal("29.99"))
                .stockQuantity(10)
                .build();
    }

    @Test
    void createOrder_withValidRequest_calculatesTotalAndReducesStock() {
        OrderItemRequest itemRequest = OrderItemRequest.builder()
                .productId(1L)
                .quantity(2)
                .build();

        OrderRequest orderRequest = OrderRequest.builder()
                .customerName("Jane Doe")
                .customerEmail("jane@example.com")
                .items(List.of(itemRequest))
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order result = orderService.createOrder(orderRequest);

        assertThat(result).isNotNull();
        assertThat(result.getCustomerName()).isEqualTo("Jane Doe");
        assertThat(result.getStatus()).isEqualTo("Confirmed");
        assertThat(result.getTotalPrice()).isEqualByComparingTo("59.98");
        assertThat(result.getOrderItems()).hasSize(1);
        assertThat(sampleProduct.getStockQuantity()).isEqualTo(8);

        verify(orderRepository, times(1)).save(any(Order.class));
    }

    @Test
    void createOrder_withMultipleItems_sumsTotalPriceCorrectly() {
        Product secondProduct = Product.builder()
                .id(2L)
                .name("Keyboard")
                .price(new BigDecimal("49.50"))
                .stockQuantity(5)
                .build();

        OrderItemRequest item1 = OrderItemRequest.builder().productId(1L).quantity(2).build();
        OrderItemRequest item2 = OrderItemRequest.builder().productId(2L).quantity(1).build();

        OrderRequest orderRequest = OrderRequest.builder()
                .customerName("John Smith")
                .customerEmail("john@example.com")
                .items(List.of(item1, item2))
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.findById(2L)).thenReturn(Optional.of(secondProduct));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order result = orderService.createOrder(orderRequest);

        // (29.99 * 2) + (49.50 * 1) = 59.98 + 49.50 = 109.48
        assertThat(result.getTotalPrice()).isEqualByComparingTo("109.48");
        assertThat(result.getOrderItems()).hasSize(2);
    }

    @Test
    void createOrder_whenProductNotFound_throwsResourceNotFoundException() {
        OrderItemRequest itemRequest = OrderItemRequest.builder()
                .productId(999L)
                .quantity(1)
                .build();

        OrderRequest orderRequest = OrderRequest.builder()
                .customerName("Jane Doe")
                .customerEmail("jane@example.com")
                .items(List.of(itemRequest))
                .build();

        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.createOrder(orderRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void createOrder_whenInsufficientStock_throwsInsufficientStockException() {
        OrderItemRequest itemRequest = OrderItemRequest.builder()
                .productId(1L)
                .quantity(100) // more than the 10 in stock
                .build();

        OrderRequest orderRequest = OrderRequest.builder()
                .customerName("Jane Doe")
                .customerEmail("jane@example.com")
                .items(List.of(itemRequest))
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        assertThatThrownBy(() -> orderService.createOrder(orderRequest))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Wireless Mouse");

        verify(orderRepository, never()).save(any(Order.class));
        // Stock must remain untouched since the order failed
        assertThat(sampleProduct.getStockQuantity()).isEqualTo(10);
    }

    @Test
    void createOrder_setsOrderReferenceOnEachOrderItem() {
        OrderItemRequest itemRequest = OrderItemRequest.builder()
                .productId(1L)
                .quantity(1)
                .build();

        OrderRequest orderRequest = OrderRequest.builder()
                .customerName("Jane Doe")
                .customerEmail("jane@example.com")
                .items(List.of(itemRequest))
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        when(orderRepository.save(orderCaptor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        Order result = orderService.createOrder(orderRequest);

        assertThat(result.getOrderItems().get(0).getOrder()).isSameAs(result);
    }

    @Test
    void getAllOrders_returnsAllOrdersFromRepository() {
        Order order = Order.builder().id(1L).customerName("Jane").status("Confirmed").build();
        when(orderRepository.findAll()).thenReturn(List.of(order));

        List<Order> result = orderService.getAllOrders();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getCustomerName()).isEqualTo("Jane");
    }

    @Test
    void getOrderById_whenOrderExists_returnsOrder() {
        Order order = Order.builder().id(5L).customerName("Jane").build();
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order));

        Order result = orderService.getOrderById(5L);

        assertThat(result.getId()).isEqualTo(5L);
    }

    @Test
    void getOrderById_whenOrderDoesNotExist_throwsResourceNotFoundException() {
        when(orderRepository.findById(123L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrderById(123L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("123");
    }
}
