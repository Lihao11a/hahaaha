
package com.mall.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceLogicDemoTest {

    // 教学用依赖：模拟商品价格查询
    interface ProductPriceReader {
        BigDecimal findPrice(long productId);
    }

    // 教学用业务类：演示真实的业务计算
    static class OrderPricingLogic {

        private final ProductPriceReader priceReader;

        OrderPricingLogic(ProductPriceReader priceReader) {
            this.priceReader = priceReader;
        }

        BigDecimal calculateTotal(long productId, int quantity) {

            if (quantity <= 0) {
                throw new IllegalArgumentException(
                        "购买数量必须大于0"
                );
            }

            BigDecimal price = priceReader.findPrice(productId);

            if (price == null) {
                throw new IllegalArgumentException(
                        "商品不存在"
                );
            }

            return price.multiply(BigDecimal.valueOf(quantity));
        }
    }

    @Mock
    private ProductPriceReader priceReader;

    // 测试1：正常计算金额
    @Test
    void shouldCalculateTotalCorrectly() {

        when(priceReader.findPrice(1001L))
                .thenReturn(new BigDecimal("19.90"));

        OrderPricingLogic service =
                new OrderPricingLogic(priceReader);

        BigDecimal total = service.calculateTotal(1001L, 2);

        assertEquals(new BigDecimal("39.80"), total);

        verify(priceReader).findPrice(1001L);
    }

    // 测试2：非法数量不应该查询商品
    @Test
    void shouldRejectZeroQuantity() {

        OrderPricingLogic service =
                new OrderPricingLogic(priceReader);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.calculateTotal(1001L, 0)
        );

        verifyNoInteractions(priceReader);
    }

    // 测试3：商品不存在
    @Test
    void shouldRejectMissingProduct() {

        when(priceReader.findPrice(9999L))
                .thenReturn(null);

        OrderPricingLogic service =
                new OrderPricingLogic(priceReader);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.calculateTotal(9999L, 2)
        );

        verify(priceReader).findPrice(9999L);
    }
}
