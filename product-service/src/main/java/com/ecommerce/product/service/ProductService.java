package com.ecommerce.product.service;

import com.ecommerce.product.dto.request.CreateProductRequest;
import com.ecommerce.product.dto.request.UpdateProductRequest;
import com.ecommerce.product.dto.response.ProductResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface ProductService {

    ProductResponse create(CreateProductRequest request);

    ProductResponse findById(UUID id);

    Page<ProductResponse> findAll(Pageable pageable);

    List<ProductResponse> findByCategory(String category);

    ProductResponse update(UUID id, UpdateProductRequest request);

    void deactivate(UUID id);
}
