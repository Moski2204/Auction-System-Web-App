package ca.yorku.itec4020.auth.controller;

import ca.yorku.itec4020.auth.dto.BidForm;
import ca.yorku.itec4020.auth.dto.CatalogueItemView;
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

import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/auction")
public class AuctionPageController {
    private final RestTemplate restTemplate;
    private final String catalogueBaseUrl;

    public AuctionPageController(RestTemplate restTemplate,
                                 @Value("${CATALOGUE_SERVICE_URL:http://localhost:8082}") String catalogueBaseUrl) {
        this.restTemplate = restTemplate;
        this.catalogueBaseUrl = catalogueBaseUrl;
    }

    @GetMapping("/{id}")
    public String showAuction(@PathVariable Long id,
                              @RequestParam(value = "error", required = false) String error,
                              @RequestParam(value = "success", required = false) String success,
                              Model model,
                              HttpSession session) {
        Optional<CatalogueItemView> opt = fetchItem(id);
        if (opt.isEmpty()) {
            model.addAttribute("error", "Item not found");
            return "catalogue";
        }
        CatalogueItemView item = opt.get();
        if (!item.isActive()) {
            return "redirect:/auction/" + id + "/ended";
        }
        model.addAttribute("item", item);
        model.addAttribute("bid", new BidForm());
        if (error != null) model.addAttribute("error", error);
        if (success != null) model.addAttribute("success", success);
        return "auction";
    }

    @PostMapping("/{id}/bid")
    public String placeBid(@PathVariable Long id,
                           @Valid @ModelAttribute("bid") BidForm bidForm,
                           BindingResult bindingResult,
                           HttpSession session,
                            Model model) {
        Object userObj = session.getAttribute("username");
        if (userObj == null) {
            return "redirect:/signin";
        }
        String username = userObj.toString();

        if (bindingResult.hasErrors()) {
            Optional<CatalogueItemView> item = fetchItem(id);
            item.ifPresent(it -> model.addAttribute("item", it));
            return "auction";
        }

        Map<String, Object> payload = Map.of(
                "username", username,
                "amount", bidForm.getAmount()
        );

        String url = catalogueBaseUrl + "/api/auctions/" + id + "/bids";
        try {
            restTemplate.postForEntity(url, payload, Map.class);
            return "redirect:/auction/" + id + "?success=Bid+accepted";
        } catch (HttpStatusCodeException ex) {
            String msg = "Bid failed";
            try {
                // Try to surface backend error message if present
                Map<?, ?> body = ex.getResponseBodyAs(Map.class);
                Object err = body != null ? body.get("error") : null;
                if (err instanceof String s && !s.isBlank()) {
                    msg = s;
                }
            } catch (Exception ignored) { }
            model.addAttribute("error", msg);
            Optional<CatalogueItemView> item = fetchItem(id);
            item.ifPresent(it -> model.addAttribute("item", it));
            return "auction";
        }
    }

    @PostMapping("/{id}/buy")
    public String buyNow(@PathVariable Long id, HttpSession session, Model model) {
        Object userObj = session.getAttribute("username");
        if (userObj == null) {
            return "redirect:/signin";
        }
        String username = userObj.toString();

        Map<String, Object> payload = Map.of(
                "username", username,
                "amount", 0
        );
        String url = catalogueBaseUrl + "/api/auctions/" + id + "/buy";
        try {
            restTemplate.postForEntity(url, payload, Map.class);
            return "redirect:/auction/" + id + "/ended";
        } catch (HttpStatusCodeException ex) {
            String msg = "Buy Now failed";
            try {
                Map<?, ?> body = ex.getResponseBodyAs(Map.class);
                Object err = body != null ? body.get("error") : null;
                if (err instanceof String s && !s.isBlank()) {
                    msg = s;
                }
            } catch (Exception ignored) { }
            model.addAttribute("error", msg);
            Optional<CatalogueItemView> item = fetchItem(id);
            item.ifPresent(it -> model.addAttribute("item", it));
            return "auction";
        }
    }

    @GetMapping("/{id}/status")
    @ResponseBody
    public ResponseEntity<Map> status(@PathVariable Long id) {
        String url = catalogueBaseUrl + "/api/auctions/" + id + "/status";
        try {
            ResponseEntity<Map> resp = restTemplate.getForEntity(url, Map.class);
            return ResponseEntity.status(resp.getStatusCode()).body(resp.getBody());
        } catch (HttpStatusCodeException ex) {
            return ResponseEntity.status(ex.getStatusCode()).build();
        }
    }

    @GetMapping("/{id}/ended")
    public String ended(@PathVariable Long id, HttpSession session, Model model) {
        Optional<CatalogueItemView> opt = fetchItem(id);
        if (opt.isEmpty()) {
            model.addAttribute("error", "Item not found");
            return "catalogue";
        }
        CatalogueItemView item = opt.get();
        model.addAttribute("item", item);

        String winner = item.getHighestBidder();
        Object currentUserObj = session.getAttribute("username");
        if (winner != null && currentUserObj != null
                && winner.equalsIgnoreCase(currentUserObj.toString())) {
            session.setAttribute("lastWonItemId", id);
        }
        return "auction-ended";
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
}
