package com.mall.controller;

import com.mall.domain.Product;
import com.mall.repository.ProductCatalog;
import com.mall.repository.ProductFileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.math.BigDecimal;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "mall.product-file-path=src/test/resources/products-test.csv")
@AutoConfigureMockMvc
class OrderControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductCatalog productCatalog;

    @Autowired
    private ProductFileRepository productFileRepository;

    @BeforeEach
    void resetStock() throws IOException {
        for (Product product : productFileRepository.loadProducts()) {
            productCatalog.add(product);
        }
    }

    @Test
    void createsOrderAndUpdatesStockVisibleFromProductApi() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":10001,"productId":1001,"quantity":2}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNo", startsWith("ORD")))
                .andExpect(jsonPath("$.userId").value(10001))
                .andExpect(jsonPath("$.productId").value(1001))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.totalAmount").value(598.0))
                .andExpect(jsonPath("$.status").value("CREATED"));

        mockMvc.perform(get("/api/products/1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(8));
    }

    @Test
    void calculatesDecimalAmountsWithoutFloatingPointError() throws Exception {
        assertEquals(new BigDecimal("0.10"), productCatalog.findById(1002L).getPrice());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":10001,"productId":1002,"quantity":3}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(0.3));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"productId\":1001,\"quantity\":2}",
            "{\"userId\":null,\"productId\":1001,\"quantity\":2}",
            "{\"userId\":0,\"productId\":1001,\"quantity\":2}",
            "{\"userId\":-1,\"productId\":1001,\"quantity\":2}",
            "{\"userId\":10001,\"quantity\":2}",
            "{\"userId\":10001,\"productId\":null,\"quantity\":2}",
            "{\"userId\":10001,\"productId\":0,\"quantity\":2}",
            "{\"userId\":10001,\"productId\":-1,\"quantity\":2}",
            "{\"userId\":10001,\"productId\":1001}",
            "{\"userId\":10001,\"productId\":1001,\"quantity\":null}",
            "{\"userId\":10001,\"productId\":1001,\"quantity\":0}",
            "{\"userId\":10001,\"productId\":1001,\"quantity\":-1}"
    })
    void rejectsInvalidFieldsWithoutChangingStock(String request) throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());

        assertEquals(10, productCatalog.findById(1001L).getStock());
    }

    @Test
    void returnsNotFoundForUnknownProduct() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":10001,"productId":9999,"quantity":1}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("商品不存在，productId=9999"));
    }

    @Test
    void rejectsInsufficientStockWithoutPartialDeduction() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":10001,"productId":1001,"quantity":11}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", startsWith("库存不足")));

        assertEquals(10, productCatalog.findById(1001L).getStock());
    }

    @Test
    void allowsExactStockAndRejectsNextOrder() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":10001,"productId":1001,"quantity":10}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":10001,"productId":1001,"quantity":1}
                                """))
                .andExpect(status().isConflict());

        assertEquals(0, productCatalog.findById(1001L).getStock());
    }
}
