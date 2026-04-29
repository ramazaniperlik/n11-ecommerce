package com.n11Bootcamp.product_service.repository;

import com.n11Bootcamp.product_service.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
