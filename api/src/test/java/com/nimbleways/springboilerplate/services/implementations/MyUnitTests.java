package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(SpringExtension.class)
@UnitTest
public class MyUnitTests {

    @Mock
    private NotificationService notificationService;
    @Mock
    private ProductRepository productRepository;
    @InjectMocks
    private ProductService productService;

    @Test
    public void shouldSaveProductAndNotifyDelay() {
        // GIVEN
        Product product = new Product(null, 15, 0, "NORMAL", "RJ45 Cable", null, null, null);

        Mockito.when(productRepository.save(product)).thenReturn(product);

        // WHEN
        productService.notifyDelay(product.getLeadTime(), product);

        // THEN
        assertEquals(0, product.getAvailable());
        assertEquals(15, product.getLeadTime());
        Mockito.verify(productRepository, Mockito.times(1)).save(product);
        Mockito.verify(notificationService, Mockito.times(1)).sendDelayNotification(product.getLeadTime(), product.getName());
    }

    @Test
    public void shouldNotifyWhenRestockExceedsSeasonEnd() {
        // GIVEN
        Product product = new Product(
                null, 15, 5, "SEASONAL", "fraise",
                null, LocalDate.now().minusDays(10),
                LocalDate.now().plusDays(5)
        );

        // WHEN
        productService.handleSeasonalProduct(product);

        // THEN
        assertEquals(0, product.getAvailable());
        Mockito.verify(productRepository).save(product);
        Mockito.verify(notificationService).sendOutOfStockNotification(product.getName());
    }

    @Test
    public void shouldNotifyWhenSeasonHasNotStarted() {
        // GIVEN
        Product product = new Product(
                null, 15, 5, "SEASONAL", "fraise",
                null, LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(30)
        );

        // WHEN
        productService.handleSeasonalProduct(product);

        // THEN
        assertEquals(5, product.getAvailable());
        Mockito.verify(productRepository).save(product);
        Mockito.verify(notificationService).sendOutOfStockNotification(product.getName());
    }

    @Test
    public void shouldNotifyDelayWhenRestockIsWithinSeason() {
        // GIVEN
        Product product = new Product(
                null, 15, 0, "SEASONAL", "fraise",
                null, LocalDate.now().minusDays(5),
                LocalDate.now().plusDays(30)
        );

        // WHEN
        productService.handleSeasonalProduct(product);

        // THEN
        assertEquals(0, product.getAvailable());
        assertEquals(15, product.getLeadTime());
        Mockito.verify(productRepository).save(product);
        Mockito.verify(notificationService)
                .sendDelayNotification(product.getLeadTime(), product.getName());
    }

    @Test
    public void shouldDecreaseStockForNonExpiredProduct() {
        // GIVEN
        Product product = new Product(
                null, 15, 5, "EXPIRABLE", "creme",
                LocalDate.now().plusDays(10), null, null
        );

        // WHEN
        productService.handleExpirableProduct(product);

        // THEN
        assertEquals(4, product.getAvailable());
        Mockito.verify(productRepository).save(product);
        Mockito.verifyNoInteractions(notificationService);
    }

    @Test
    public void shouldNotifyExpirationForExpiredProduct() {
        // GIVEN
        Product product = new Product(
                null, 15, 5, "EXPIRABLE", "creme",
                LocalDate.now().minusDays(1), null, null
        );

        // WHEN
        productService.handleExpirableProduct(product);

        // THEN
        assertEquals(0, product.getAvailable());
        Mockito.verify(productRepository).save(product);
        Mockito.verify(notificationService)
                .sendExpirationNotification(product.getName(), product.getExpiryDate());
    }

    @Test
    public void shouldNotifyExpirationWhenNonExpiredProductIsOutOfStock() {
        // GIVEN
        Product product = new Product(
                null, 15, 0, "EXPIRABLE", "creme",
                LocalDate.now().plusDays(10), null, null
        );

        // WHEN
        productService.handleExpirableProduct(product);

        // THEN
        assertEquals(0, product.getAvailable());
        Mockito.verify(productRepository).save(product);
        Mockito.verify(notificationService)
                .sendExpirationNotification(product.getName(), product.getExpiryDate());
    }
}