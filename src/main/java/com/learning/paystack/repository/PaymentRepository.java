package com.learning.paystack.repository;

import com.learning.paystack.entity.Payment;
import com.learning.paystack.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByReference(String reference);

    List<Payment> findByEmail(String email);

    List<Payment> findByStatus(PaymentStatus status);

    boolean existsByReference(String reference);
}
