package com.n11Bootcamp.product_service.service;

import com.n11Bootcamp.product_service.dto.ProductRequest;
import com.n11Bootcamp.product_service.dto.ProductResponse;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface ProductService {

    List<ProductResponse> getAllProducts(int page);

    ProductResponse getProductById(UUID id);

    ProductResponse createProduct(ProductRequest request, MultipartFile image);

    Resource getProductImage(String fileName);

    ProductResponse updateProduct(UUID id, ProductRequest request);

    void deleteProduct(UUID id);
}
