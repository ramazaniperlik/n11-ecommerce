package com.n11Bootcamp.product_service.service;

import com.n11Bootcamp.product_service.dto.ProductRequest;
import com.n11Bootcamp.product_service.dto.ProductResponse;

import java.util.List;
import java.util.UUID;

public interface ProductService {

    List<ProductResponse> getAllProducts(int page);

    ProductResponse getProductById(UUID id);

    ProductResponse createProduct(ProductRequest request);

    ProductResponse updateProduct(UUID id, ProductRequest request);

    void deleteProduct(UUID id);
}
