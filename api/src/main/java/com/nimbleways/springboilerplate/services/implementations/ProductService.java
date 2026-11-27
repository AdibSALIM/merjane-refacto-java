package com.nimbleways.springboilerplate.services.implementations;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.ProductRepository;

@Service
public class ProductService {

    @Autowired
    ProductRepository pr;

    @Autowired
    NotificationService ns;

    public void notifyDelay(int leadTime, Product p) {
        p.setLeadTime(leadTime);
        pr.save(p);
        ns.sendDelayNotification(leadTime, p.getName());
    }

    public void handleSeasonalProduct(Product p) {
        if (LocalDate.now().plusDays(p.getLeadTime()).isAfter(p.getSeasonEndDate())) {
            ns.sendOutOfStockNotification(p.getName());
            p.setAvailable(0);
            pr.save(p);
        } else if (p.getSeasonStartDate().isAfter(LocalDate.now())) {
            ns.sendOutOfStockNotification(p.getName());
            pr.save(p);
        } else {
            notifyDelay(p.getLeadTime(), p);
        }
    }

    public void handleExpiredProduct(Product p) {
        if (p.getAvailable() > 0 && p.getExpiryDate().isAfter(LocalDate.now())) {
            decrementStock(p);
        } else {
            ns.sendExpirationNotification(p.getName(), p.getExpiryDate());
            p.setAvailable(0);
            pr.save(p);
        }
    }

    public void processProduct(Product product) {
        switch (product.getType()) {
            case "NORMAL":
                if (product.getAvailable() > 0) {
                    decrementStock(product);
                } else if (product.getLeadTime() > 0) {
                    notifyDelay(product.getLeadTime(), product);
                }
                break;

            case "SEASONAL":
                if (LocalDate.now().isAfter(product.getSeasonStartDate())
                        && LocalDate.now().isBefore(product.getSeasonEndDate())
                        && product.getAvailable() > 0) {
                    decrementStock(product);
                } else {
                    handleSeasonalProduct(product);
                }
                break;

            case "EXPIRABLE":
                handleExpiredProduct(product);
                break;

            default:
                break;
        }
    }

    private void decrementStock(Product product) {
        product.setAvailable(product.getAvailable() - 1);
        pr.save(product);
    }
}