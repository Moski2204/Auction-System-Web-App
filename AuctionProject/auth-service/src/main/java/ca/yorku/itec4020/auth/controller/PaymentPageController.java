package ca.yorku.itec4020.auth.controller;

import ca.yorku.itec4020.auth.dto.CatalogueItemView;
import ca.yorku.itec4020.auth.dto.PaymentForm;
import ca.yorku.itec4020.auth.dto.PaymentView;
import ca.yorku.itec4020.auth.entity.User;
import ca.yorku.itec4020.auth.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/payment")
public class PaymentPageController {
    private final RestTemplate restTemplate;
    private final UserRepository users;
    private final String catalogueBaseUrl;
    private final String paymentBaseUrl;

    public PaymentPageController(RestTemplate restTemplate,
                                 UserRepository users,
                                 @Value("${CATALOGUE_SERVICE_URL:http://localhost:8082}") String catalogueBaseUrl,
                                 @Value("${PAYMENT_SERVICE_URL:http://localhost:8083}") String paymentBaseUrl) {
        this.restTemplate = restTemplate;
        this.users = users;
        this.catalogueBaseUrl = catalogueBaseUrl;
        this.paymentBaseUrl = paymentBaseUrl;
    }

    @GetMapping
    public String paymentPlaceholder(HttpSession session, Model model) {
        Long itemId = (Long) session.getAttribute("lastWonItemId");
        if (itemId == null) {
            model.addAttribute("error", "No recent winning auction found.");
            return "catalogue";
        }
        Optional<CatalogueItemView> optItem = fetchItem(itemId);
        if (optItem.isEmpty()) {
            model.addAttribute("error", "Item not found.");
            return "catalogue";
        }
        CatalogueItemView item = optItem.get();
        model.addAttribute("item", item);
        model.addAttribute("expediteSurcharge", 25);
        return "payment-placeholder";
    }

    @GetMapping("/{itemId}/pay-now")
    public String showPaymentForm(@PathVariable Long itemId,
                                  @RequestParam("finalAmount") int finalAmount,
                                  @RequestParam("expedite") boolean expedite,
                                  HttpSession session,
                                  Model model) {
        User current = ensureLoggedIn(session);
        Optional<CatalogueItemView> optItem = fetchItem(itemId);
        if (optItem.isEmpty()) {
            model.addAttribute("error", "Item not found.");
            return "catalogue";
        }
        CatalogueItemView item = optItem.get();

        PaymentForm form = new PaymentForm();
        form.setAmount(finalAmount);
        form.setCardHolderName(current.getFirstName() + " " + current.getLastName());
        form.setExpedite(expedite);

        model.addAttribute("item", item);
        model.addAttribute("user", current);
        model.addAttribute("paymentForm", form);
        return "payment-form";
    }

    @PostMapping("/{itemId}/pay-now")
    public String handlePayment(@PathVariable Long itemId,
                                @Valid @ModelAttribute("paymentForm") PaymentForm form,
                                BindingResult bindingResult,
                                HttpSession session,
                                Model model) {
        User current = ensureLoggedIn(session);
        Optional<CatalogueItemView> optItem = fetchItem(itemId);
        if (optItem.isEmpty()) {
            model.addAttribute("error", "Item not found.");
            return "catalogue";
        }
        CatalogueItemView item = optItem.get();
        if (bindingResult.hasErrors()) {
            model.addAttribute("item", item);
            model.addAttribute("user", current);
            return "payment-form";
        }

        Map<String, Object> body = Map.of(
                "itemId", itemId,
                "amount", BigDecimal.valueOf(form.getAmount()),
                "cardHolderName", form.getCardHolderName(),
                "cardNumber", form.getCardNumber(),
                "cardExpiry", form.getCardExpiry(),
                "cvv", form.getCvv(),
                "expedite", form.getExpedite()
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-Auth-User", current.getUsername());
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map> resp =
                    restTemplate.postForEntity(paymentBaseUrl + "/api/payments", entity, Map.class);
            Object idObj = resp.getBody() != null ? resp.getBody().get("id") : null;
            Long paymentId = idObj instanceof Number ? ((Number) idObj).longValue() : null;
            if (paymentId == null) {
                model.addAttribute("error", "Payment failed.");
                model.addAttribute("item", item);
                model.addAttribute("user", current);
                return "payment-form";
            }
            return "redirect:/payment/receipt/" + paymentId;
        } catch (HttpStatusCodeException ex) {
            model.addAttribute("error", "Payment failed: " + ex.getStatusCode());
            model.addAttribute("item", item);
            model.addAttribute("user", current);
            return "payment-form";
        }
    }

    @GetMapping("/receipt/{id}")
    public String receipt(@PathVariable Long id, HttpSession session, Model model) {
        User current = ensureLoggedIn(session);

        PaymentView payment = fetchPayment(id).orElse(null);
        if (payment == null) {
            model.addAttribute("error", "Payment not found.");
            return "catalogue";
        }
        Optional<CatalogueItemView> optItem = fetchItem(payment.getItemId());
        if (optItem.isEmpty()) {
            model.addAttribute("error", "Item not found.");
            return "catalogue";
        }

        CatalogueItemView item = optItem.get();
        int shippingDays = payment.isExpedite() ? 2 : 5;

        model.addAttribute("payment", payment);
        model.addAttribute("item", item);
        model.addAttribute("buyer", current);
        model.addAttribute("shippingDays", shippingDays);
        return "payment-receipt";
    }

    private Optional<CatalogueItemView> fetchItem(Long id) {
        String url = catalogueBaseUrl + "/api/auctions/" + id;
        try {
            ResponseEntity<CatalogueItemView> resp =
                    restTemplate.getForEntity(url, CatalogueItemView.class);
            return Optional.ofNullable(resp.getBody());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private Optional<PaymentView> fetchPayment(Long id) {
        String url = paymentBaseUrl + "/api/payments/" + id;
        try {
            ResponseEntity<PaymentView> resp =
                    restTemplate.getForEntity(url, PaymentView.class);
            return Optional.ofNullable(resp.getBody());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private User ensureLoggedIn(HttpSession session) {
        Object usernameObj = session.getAttribute("username");
        if (usernameObj == null) {
            throw new IllegalStateException("User must be signed in for this action.");
        }
        String username = usernameObj.toString();
        return users.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Current user not found."));
    }
}

