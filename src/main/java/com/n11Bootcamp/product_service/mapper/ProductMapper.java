package com.n11Bootcamp.product_service.mapper;

import com.n11Bootcamp.product_service.dto.ProductRequest;
import com.n11Bootcamp.product_service.dto.ProductResponse;
import com.n11Bootcamp.product_service.entity.Product;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ProductMapper {

    Product toEntity(ProductRequest request);

    ProductResponse toResponse(Product product);

    void updateEntity(@MappingTarget Product product, ProductRequest request);
}
