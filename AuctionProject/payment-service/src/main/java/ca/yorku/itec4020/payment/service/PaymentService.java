package ca.yorku.itec4020.payment.service;

import ca.yorku.itec4020.payment.dto.PaymentCreateRequest;
import ca.yorku.itec4020.payment.dto.PaymentResponse;
import ca.yorku.itec4020.payment.entity.Payment;
import ca.yorku.itec4020.payment.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final RestTemplate restTemplate;
    private final String auctionBaseUrl;

    public PaymentService(PaymentRepository payments,
                          RestTemplate restTemplate,
                          @Value("${auction.base-url:http://catalogue-auction-service:8082}") String auctionBaseUrl) {
        this.payments = payments;
        this.restTemplate = restTemplate;
        this.auctionBaseUrl = auctionBaseUrl;
    }

    @Transactional
    public Long createPayment(String buyerUsername, PaymentCreateRequest req) {
        // Verify the winner by calling the auction service
        String url = auctionBaseUrl + "/api/auctions/" + req.itemId() + "/status";
        ResponseEntity<Map> res = restTemplate.getForEntity(url, Map.class);
        if (!res.getStatusCode().is2xxSuccessful() || res.getBody() == null) {
            throw new IllegalArgumentException("Item not found or auction unavailable");
        }
        Object hb = res.getBody().get("highestBidder");
        String highestBidder = hb != null ? String.valueOf(hb) : null;
        if (highestBidder == null || buyerUsername == null || !highestBidder.equalsIgnoreCase(buyerUsername)) {
            throw new SecurityException("Only the winning bidder can pay");
        }

        Payment payment = Payment.builder()
                .itemId(req.itemId())
                .buyerUsername(buyerUsername)
                .amount(req.amount().intValue())
                .cardHolderName(req.cardHolderName())
                .cardExpiry(req.cardExpiry())
                .expedite(Boolean.TRUE.equals(req.expedite()))
                .build();
        payments.save(payment);
        return payment.getId();
    }

    public PaymentResponse get(Long id) {
        Payment p = payments.findById(id).orElse(null);
        if (p == null) return null;
        return new PaymentResponse(p.getId(), p.getAmount(), p.getCardHolderName(), p.getCardExpiry(),
                p.getItemId(), p.getBuyerUsername(), Boolean.TRUE.equals(p.getExpedite()));
    }
}

