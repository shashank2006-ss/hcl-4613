package com.ecommerce.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.math.BigDecimal;
import java.util.List;

@FeignClient(name = "PRODUCT-SERVICE")
public interface ProductClient {

    record BatchRequest(List<Long> productIds) {}
    record ProductDto(Long id, Long vendorId, String name, String sku,
                      BigDecimal price, String status, boolean purchasable) {}

    @PostMapping("/internal/products/batch-validate")
    List<ProductDto> batchValidate(@RequestBody BatchRequest request);
}