package ca.yorku.itec4020.auth.controller;

import ca.yorku.itec4020.auth.dto.CatalogueForm;
import ca.yorku.itec4020.auth.dto.CatalogueItemView;
import ca.yorku.itec4020.auth.dto.ItemForm;
import ca.yorku.itec4020.auth.entity.User;
import ca.yorku.itec4020.auth.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
public class CataloguePageController {
    private final RestTemplate restTemplate;
    private final UserRepository users;
    private final String catalogueBaseUrl;

    public CataloguePageController(RestTemplate restTemplate,
                                   UserRepository users,
                                   @Value("${CATALOGUE_SERVICE_URL:http://localhost:8082}") String catalogueBaseUrl) {
        this.restTemplate = restTemplate;
        this.users = users;
        this.catalogueBaseUrl = catalogueBaseUrl;
    }

    @GetMapping("/catalogue")
    public String showCatalogue(@RequestParam(value = "keyword", required = false) String keyword,
                                Model model,
                                HttpSession session) {
        CatalogueForm form = new CatalogueForm();
        form.setKeyword(keyword);

        UriComponentsBuilder builder = UriComponentsBuilder
                .fromHttpUrl(catalogueBaseUrl + "/api/catalogue/items");
        if (StringUtils.hasText(keyword)) {
            builder.queryParam("keyword", keyword);
        }
        URI uri = builder.build(true).toUri();

        ResponseEntity<CatalogueItemView[]> resp =
                restTemplate.getForEntity(uri, CatalogueItemView[].class);
        List<CatalogueItemView> items = resp.getBody() != null
                ? Arrays.asList(resp.getBody())
                : Collections.emptyList();
        List<CatalogueItemView> activeItems = items.stream()
                .filter(CatalogueItemView::isActive)
                .toList();
        form.setItems(activeItems);

        Object usernameObj = session.getAttribute("username");
        Object userIdObj = session.getAttribute("userId");
        if (usernameObj != null) {
            StringBuilder welcome = new StringBuilder("Signed in as ")
                    .append(usernameObj.toString());
            if (userIdObj != null) {
                welcome.append(" (ID ").append(userIdObj.toString()).append(")");
            }
            model.addAttribute("welcome", welcome.toString());
        }

        model.addAttribute("catalogueForm", form);
        return "catalogue";
    }

    @GetMapping("/catalogue/clear")
    public String clearSearch() {
        return "redirect:/catalogue";
    }

    @GetMapping("/catalogue/items/new")
    public String showNewItemForm(Model model, HttpSession session) {
        ensureLoggedIn(session);
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new ItemForm());
        }
        model.addAttribute("auctionTypes", List.of("FORWARD", "DUTCH"));
        return "item-form";
    }

    @PostMapping("/catalogue/items/new")
    public String handleNewItem(@Valid @ModelAttribute("form") ItemForm form,
                                BindingResult bindingResult,
                                Model model,
                                HttpSession session) {
        User current = ensureLoggedIn(session);
        if (bindingResult.hasErrors()) {
            model.addAttribute("auctionTypes", List.of("FORWARD", "DUTCH"));
            return "item-form";
        }

        Map<String, Object> body = Map.of(
                "itemName", form.getItemName(),
                "itemDescription", form.getItemDescription(),
                "startingPrice", form.getStartingPrice(),
                "reservePrice", form.getReservePrice(),
                "auctionType", form.getAuctionType(),
                "endTime", form.getEndTime().toString()
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-Auth-User", current.getUsername());
        headers.add("X-Auth-UserId", current.getId() != null ? current.getId().toString() : null);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        restTemplate.postForEntity(catalogueBaseUrl + "/api/catalogue/items", entity, CatalogueItemView.class);

        return "redirect:/catalogue";
    }

    @PostMapping("/catalogue/select")
    public String selectItem(@RequestParam("selectedItemId") Long id, HttpSession session) {
        session.setAttribute("selectedItemId", id);
        return "redirect:/auction/" + id;
    }

    @GetMapping("/catalogue/items/{id}/update-price")
    public String showUpdatePrice(@PathVariable Long id, Model model, HttpSession session) {
        ensureLoggedIn(session);
        CatalogueItemView item = fetchItem(id).orElse(null);
        if (item == null) {
            model.addAttribute("error", "Item not found");
            return "catalogue";
        }
        model.addAttribute("item", item);
        return "update-price";
    }

    @PostMapping("/catalogue/items/{id}/update-price")
    public String updatePrice(@PathVariable Long id,
                              @RequestParam("newPrice") int newPrice,
                              HttpSession session,
                              Model model) {
        User current = ensureLoggedIn(session);

        HttpHeaders headers = new HttpHeaders();
        headers.add("X-Auth-UserId", current.getId() != null ? current.getId().toString() : null);

        HttpEntity<Void> entity = new HttpEntity<>(headers);
        String url = catalogueBaseUrl + "/api/catalogue/items/" + id + "/price?newPrice=" + newPrice;
        try {
            restTemplate.exchange(url, HttpMethod.PATCH, entity, Void.class);
            return "redirect:/catalogue";
        } catch (Exception e) {
            CatalogueItemView item = fetchItem(id).orElse(null);
            model.addAttribute("item", item);
            model.addAttribute("error", "Failed to update price: " + e.getMessage());
            return "update-price";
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
