package ca.yorku.itec4020.payment.repository;

import ca.yorku.itec4020.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {}

