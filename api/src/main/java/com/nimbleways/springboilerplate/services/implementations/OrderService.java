package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.dto.product.ProcessOrderResponse;
import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Set;

@Service
public class OrderService {

    private final ProductService productService;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    @Autowired
    public OrderService(ProductService productService,
                        ProductRepository productRepository,
                        OrderRepository orderRepository) {
        this.productService = productService;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    public ProcessOrderResponse processOrder(Long orderId) {
        Order order = orderRepository.findById(orderId).get();
        Set<Product> products = order.getItems();
        for (Product product : products) {
            if (product.getType().equals("NORMAL")) {
                if (product.getAvailable() > 0) {
                    product.setAvailable(product.getAvailable() - 1);
                    productRepository.save(product);
                } else {
                    int leadTime = product.getLeadTime();
                    if (leadTime > 0) {
                        productService.notifyDelay(leadTime, product);
                    }
                }
            } else if (product.getType().equals("SEASONAL")) {
                // Add new season rules
                if ((LocalDate.now().isAfter(product.getSeasonStartDate()) && LocalDate.now().isBefore(product.getSeasonEndDate())
                        && product.getAvailable() > 0)) {
                    product.setAvailable(product.getAvailable() - 1);
                    productRepository.save(product);
                } else {
                    productService.handleSeasonalProduct(product);
                }
            } else if (product.getType().equals("EXPIRABLE")) {
                if (product.getAvailable() > 0 && product.getExpiryDate().isAfter(LocalDate.now())) {
                    product.setAvailable(product.getAvailable() - 1);
                    productRepository.save(product);
                } else {
                    productService.handleExpiredProduct(product);
                }
            }
        }
        return new ProcessOrderResponse(order.getId());
    }
}
