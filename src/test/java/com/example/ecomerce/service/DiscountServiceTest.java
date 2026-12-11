package com.example.ecomerce.service;

import com.example.ecomerce.model.Product;
import com.example.ecomerce.pricing.DiscountStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DiscountServiceTest {

    @Test
    void usesFirstApplicableStrategy() {
        Product product = new Product();
        product.setPrice(100);
        DiscountStrategy firstStrategy = mock(DiscountStrategy.class);
        DiscountStrategy secondStrategy = mock(DiscountStrategy.class);
        when(firstStrategy.isApplicable(product)).thenReturn(true);
        when(firstStrategy.getDiscountedPrice(product)).thenReturn(BigDecimal.valueOf(85));
        when(firstStrategy.getDiscountPercentage()).thenReturn(BigDecimal.valueOf(15));

        DiscountService service = new DiscountService(List.of(firstStrategy, secondStrategy));

        assertEquals(
                new DiscountService.Discount(
                        BigDecimal.valueOf(100.0),
                        BigDecimal.valueOf(85),
                        BigDecimal.valueOf(15)),
                service.getDiscount(product));
        verify(secondStrategy, never()).isApplicable(product);
    }

    @Test
    void skipsInapplicableStrategyAndUsesNextApplicableOne() {
        Product product = new Product();
        product.setPrice(100);
        DiscountStrategy firstStrategy = mock(DiscountStrategy.class);
        DiscountStrategy secondStrategy = mock(DiscountStrategy.class);
        when(firstStrategy.isApplicable(product)).thenReturn(false);
        when(secondStrategy.isApplicable(product)).thenReturn(true);
        when(secondStrategy.getDiscountedPrice(product)).thenReturn(BigDecimal.valueOf(90));
        when(secondStrategy.getDiscountPercentage()).thenReturn(BigDecimal.TEN);

        DiscountService service = new DiscountService(List.of(firstStrategy, secondStrategy));

        assertEquals(
                new DiscountService.Discount(
                        BigDecimal.valueOf(100.0),
                        BigDecimal.valueOf(90),
                        BigDecimal.TEN),
                service.getDiscount(product));
        verify(firstStrategy, never()).getDiscountedPrice(product);
        verify(firstStrategy, never()).getDiscountPercentage();
    }

    @Test
    void failsClearlyWhenNoStrategyApplies() {
        Product product = new Product();
        DiscountStrategy strategy = mock(DiscountStrategy.class);
        when(strategy.isApplicable(product)).thenReturn(false);

        DiscountService service = new DiscountService(List.of(strategy));

        assertThrows(IllegalStateException.class, () -> service.getDiscount(product));
        verify(strategy, never()).getDiscountedPrice(product);
        verify(strategy, never()).getDiscountPercentage();
    }

    @Test
    void manualDiscountOverridesApplicableStrategies() {
        Product product = new Product();
        product.setPrice(100);
        product.setManualDiscountPercentage(BigDecimal.valueOf(25));
        DiscountStrategy strategy = mock(DiscountStrategy.class);
        when(strategy.isApplicable(product)).thenReturn(true);

        DiscountService service = new DiscountService(List.of(strategy));

        assertEquals(
                new DiscountService.Discount(
                        BigDecimal.valueOf(100.0),
                        BigDecimal.valueOf(75).setScale(2),
                        BigDecimal.valueOf(25)),
                service.getDiscount(product));
        verify(strategy, never()).isApplicable(product);
    }

    @Test
    void zeroManualDiscountLeavesAutomaticStrategiesInControl() {
        Product product = new Product();
        product.setPrice(100);
        product.setManualDiscountPercentage(BigDecimal.ZERO);
        DiscountStrategy automaticDiscount = mock(DiscountStrategy.class);
        when(automaticDiscount.isApplicable(product)).thenReturn(true);
        when(automaticDiscount.getDiscountedPrice(product)).thenReturn(BigDecimal.valueOf(85));
        when(automaticDiscount.getDiscountPercentage()).thenReturn(BigDecimal.valueOf(15));

        assertEquals(
                new DiscountService.Discount(
                        BigDecimal.valueOf(100.0),
                        BigDecimal.valueOf(85),
                        BigDecimal.valueOf(15)),
                new DiscountService(List.of(automaticDiscount)).getDiscount(product));
        verify(automaticDiscount).isApplicable(product);
    }

    @Test
    void oneHundredPercentManualDiscountProducesAZeroPrice() {
        Product product = new Product();
        product.setPrice(12.5);
        product.setManualDiscountPercentage(BigDecimal.valueOf(100));

        DiscountService.Discount discount =
                new DiscountService(List.of()).getDiscount(product);

        assertEquals(BigDecimal.ZERO.setScale(2), discount.price());
        assertEquals(BigDecimal.valueOf(100), discount.discountPercentage());
    }

}
