package com.ecommerce.cartservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(name = "PRODUCT-SERVICE")
public interface ProductClient {

    record BatchRequest(List<Long> productIds) {}

    @PostMapping("/internal/products/batch-validate")
    List<ProductValidationDto> batchValidate(@RequestBody BatchRequest request);
}