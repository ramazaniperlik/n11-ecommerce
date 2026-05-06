package com.n11Bootcamp.product_service.service.impl;

import com.n11Bootcamp.product_service.dto.ProductRequest;
import com.n11Bootcamp.product_service.dto.ProductResponse;
import com.n11Bootcamp.product_service.entity.Product;
import com.n11Bootcamp.product_service.exception.ImageStorageException;
import com.n11Bootcamp.product_service.exception.ProductNotFoundException;
import com.n11Bootcamp.product_service.mapper.ProductMapper;
import com.n11Bootcamp.product_service.repository.ProductRepository;
import com.n11Bootcamp.product_service.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    @Value("${app.product.image-dir:product-images}")
    private String imageDir;

    @Value("${app.product.image-base-url:/api/v1/products/images}")
    private String imageBaseUrl;

    @Override
    public List<ProductResponse> getAllProducts(int page) {
        return productRepository.findAll(PageRequest.of(page, 15)).stream()
                .map(this::mapProductToResponse)
                .toList();
    }

    @Override
    public ProductResponse getProductById(UUID id) {
        Product product = findProductById(id);
        return mapProductToResponse(product);
    }

    @Override
    public ProductResponse createProduct(ProductRequest request, MultipartFile image) {
        Product product = productMapper.toEntity(request);
        if (image != null && !image.isEmpty()) {
            String storedFileName = storeImage(image);
            product.setImagePath(storedFileName);
        }
        Product savedProduct = productRepository.save(product);
        return mapProductToResponse(savedProduct);
    }

    @Override
    public Resource getProductImage(String fileName) {
        try {
            Path filePath = Paths.get(imageDir).toAbsolutePath().normalize().resolve(fileName).normalize();
            Path basePath = Paths.get(imageDir).toAbsolutePath().normalize();
            if (!filePath.startsWith(basePath)) {
                throw new ImageStorageException("Invalid image file path");
            }

            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists()) {
                throw new ProductNotFoundException("Image not found: " + fileName);
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new ImageStorageException("Image could not be read", e);
        }
    }

    @Override
    public ProductResponse updateProduct(UUID id, ProductRequest request) {
        Product product = findProductById(id);
        productMapper.updateEntity(product, request);
        Product updatedProduct = productRepository.save(product);
        return mapProductToResponse(updatedProduct);
    }

    @Override
    public void deleteProduct(UUID id) {
        Product product = findProductById(id);
        productRepository.delete(product);
    }

    private Product findProductById(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("Product not found with id: " + id));
    }

    private String storeImage(MultipartFile image) {
        try {
            Path uploadPath = Paths.get(imageDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            String originalName = StringUtils.cleanPath(image.getOriginalFilename() == null ? "image" : image.getOriginalFilename());
            String extension = "";
            int dotIndex = originalName.lastIndexOf('.');
            if (dotIndex >= 0) {
                extension = originalName.substring(dotIndex);
            }

            String storedFileName = UUID.randomUUID() + extension;
            Path target = uploadPath.resolve(storedFileName);
            Files.copy(image.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return storedFileName;
        } catch (Exception e) {
            throw new ImageStorageException("Image could not be stored", e);
        }
    }

    private ProductResponse mapProductToResponse(Product product) {
        ProductResponse response = productMapper.toResponse(product);
        if (product.getImagePath() != null && !product.getImagePath().isBlank()) {
            response.setImageUrl(imageBaseUrl + "/" + product.getImagePath());
        }
        return response;
    }
}
