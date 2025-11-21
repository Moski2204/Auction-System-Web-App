package ca.yorku.itec4020.catalogue_auction.web;

import ca.yorku.itec4020.catalogue_auction.entity.CatalogueItem;
import ca.yorku.itec4020.catalogue_auction.service.CatalogueService;
import ca.yorku.itec4020.catalogue_auction.web.dto.CreateItemRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/catalogue")
public class CatalogueApiController {
    private final CatalogueService service;
    public CatalogueApiController(CatalogueService service) { this.service = service; }

    @GetMapping("/items")
    public List<CatalogueItem> list(@RequestParam(value = "keyword", required = false) String keyword) {
        if (keyword == null || keyword.isBlank()) return service.getAllItems();
        return service.searchItems(keyword);
    }

    @PostMapping("/items")
    public CatalogueItem create(@Valid @RequestBody CreateItemRequest req,
                                @RequestHeader(value = "X-Auth-User", required = false) String user,
                                @RequestHeader(value = "X-Auth-UserId", required = false) Long userId) {
        Long sellerId = userId != null ? userId : null; // optional for now
        return service.create(req, sellerId);
    }

    @PatchMapping("/items/{id}/price")
    public void updatePrice(@PathVariable Long id,
                            @RequestParam("newPrice") int newPrice,
                            @RequestHeader(value = "X-Auth-UserId", required = false) Long userId) {
        service.updateDutchPrice(id, newPrice, userId);
    }
}

