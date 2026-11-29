
package com.mall.service;

import com.mall.domain.Product;
import com.mall.dto.order.CreateOrderRequest;
import com.mall.dto.order.OrderResponse;
import com.mall.exception.ProductNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private ProductService productService;

    @Mock
    private Product product;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(productService);
    }

    // 测试1：正常创建订单
    @Test
    void shouldCreateOrderSuccessfully() {

        CreateOrderRequest request =
                createRequest(10001L, 1001L, 2);

        when(productService.getProductById(1001L))
                .thenReturn(product);

        when(product.getPrice())
                .thenReturn(new BigDecimal("19.90"));

        OrderResponse response =
                orderService.createOrder(request);

        assertNotNull(response);

        assertEquals(
                new BigDecimal("39.80"),
                response.getTotalAmount()
        );

        assertEquals("CREATED", response.getStatus());

        assertNotNull(response.getOrderNo());

        assertTrue(response.getOrderNo().startsWith("ORD"));

        verify(productService).getProductById(1001L);

        verify(product).reduceStock(2);
    }

    // 测试2：购买数量为0
    @Test
    void shouldRejectZeroQuantity() {

        CreateOrderRequest request =
                createRequest(10001L, 1001L, 0);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.createOrder(request)
        );

        assertEquals(
                "购买数量必须大于0",
                exception.getMessage()
        );

        verifyNoInteractions(productService, product);
    }

    // 测试3：下单请求为空
    @Test
    void shouldRejectNullRequest() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.createOrder(null)
        );

        assertEquals(
                "下单请求不能为空",
                exception.getMessage()
        );

        verifyNoInteractions(productService, product);
    }

    // 测试4：商品不存在
    @Test
    void shouldRejectMissingProduct() {

        CreateOrderRequest request =
                createRequest(10001L, 9999L, 2);

        when(productService.getProductById(9999L))
                .thenThrow(ProductNotFoundException.class);

        assertThrows(
                ProductNotFoundException.class,
                () -> orderService.createOrder(request)
        );

        verify(productService).getProductById(9999L);

        verifyNoInteractions(product);
    }

    // 测试辅助方法：统一创建请求对象
    private CreateOrderRequest createRequest(
            Long userId,
            Long productId,
            Integer quantity) {

        CreateOrderRequest request =
                new CreateOrderRequest();

        request.setUserId(userId);
        request.setProductId(productId);
        request.setQuantity(quantity);

        return request;
    }
}
