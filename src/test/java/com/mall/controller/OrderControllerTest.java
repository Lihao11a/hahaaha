
package com.mall.controller;

import com.mall.dto.order.CreateOrderRequest;
import com.mall.dto.order.OrderResponse;
import com.mall.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    // 测试1：非法数量应被拒绝
    @Test
    void shouldRejectZeroQuantity() throws Exception {

        String json = """
                {
                  "userId": 10001,
                  "productId": 1001,
                  "quantity": 0
                }
                """;

        mockMvc.perform(
                        post("/api/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.errors.quantity")
                        .value("购买数量必须大于0"));

        // 校验失败，不应该调用业务层
        verifyNoInteractions(orderService);
    }

    // 测试2：合法订单可以正常返回
    @Test
    void shouldCreateOrderSuccessfully() throws Exception {

        String json = """
                {
                  "userId": 10001,
                  "productId": 1001,
                  "quantity": 2
                }
                """;

        OrderResponse response = new OrderResponse(
                "TEST-ORDER-001",
                10001L,
                1001L,
                2,
                new BigDecimal("598.00"),
                "CREATED"
        );

        // 模拟 OrderService 返回订单
        when(orderService.createOrder(
                any(CreateOrderRequest.class)
        )).thenReturn(response);

        mockMvc.perform(
                        post("/api/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNo")
                        .value("TEST-ORDER-001"))
                .andExpect(jsonPath("$.status")
                        .value("CREATED"));
    }
}
