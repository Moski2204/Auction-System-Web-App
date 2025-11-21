package ca.yorku.itec4020.payment.controller;

import ca.yorku.itec4020.payment.dto.PaymentCreateRequest;
import ca.yorku.itec4020.payment.dto.PaymentResponse;
import ca.yorku.itec4020.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentApiController {
    private final PaymentService service;
    public PaymentApiController(PaymentService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<?> create(@RequestHeader(value="X-Auth-User", required = false) String username,
                                    @Valid @RequestBody PaymentCreateRequest req) {
        try {
            Long id = service.createPayment(username, req);
            return ResponseEntity.ok(new java.util.HashMap<>() {{ put("id", id); }});
        } catch (SecurityException se) {
            return ResponseEntity.status(403).body(java.util.Map.of("error", se.getMessage()));
        } catch (IllegalArgumentException iae) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", iae.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(java.util.Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> get(@PathVariable Long id) {
        PaymentResponse res = service.get(id);
        if (res == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(res);
    }
}

