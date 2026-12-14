package com.ecommerce.paymentservice.repository;

import com.ecommerce.paymentservice.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    boolean existsByProviderEventId(String providerEventId);
    List<PaymentTransaction> findByPaymentIdOrderByCreatedAtDesc(Long paymentId);
}