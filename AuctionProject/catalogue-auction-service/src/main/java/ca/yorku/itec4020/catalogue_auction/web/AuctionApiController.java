package ca.yorku.itec4020.catalogue_auction.web;

import ca.yorku.itec4020.catalogue_auction.entity.CatalogueItem;
import ca.yorku.itec4020.catalogue_auction.service.AuctionService;
import ca.yorku.itec4020.catalogue_auction.web.dto.BidRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auctions")
public class AuctionApiController {
    private final AuctionService auctionService;
    public AuctionApiController(AuctionService auctionService) { this.auctionService = auctionService; }

    @GetMapping("/{id}")
    public ResponseEntity<CatalogueItem> get(@PathVariable Long id) {
        return auctionService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> status(@PathVariable Long id) {
        Optional<Map<String, Object>> out = auctionService.buildStatus(id);
        return out.map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/bids")
    public ResponseEntity<?> bid(@PathVariable Long id, @RequestBody BidRequest req) {
        Optional<CatalogueItem> opt = auctionService.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        CatalogueItem item = opt.get();
        var v = auctionService.validateForwardBid(item, req.amount());
        if (v.isPresent()) return ResponseEntity.badRequest().body(Map.of("error", v.get()));
        boolean updated = auctionService.attemptForwardBid(id, req.amount(), req.username());
        return updated ? ResponseEntity.ok(Map.of("success", true))
                       : ResponseEntity.status(409).body(Map.of("error", "Bid collision or ended."));
    }

    @PostMapping("/{id}/buy")
    public ResponseEntity<?> buy(@PathVariable Long id, @RequestBody BidRequest req) {
        Optional<CatalogueItem> opt = auctionService.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        CatalogueItem item = opt.get();
        var v = auctionService.validateDutchBuy(item);
        if (v.isPresent()) return ResponseEntity.badRequest().body(Map.of("error", v.get()));
        boolean updated = auctionService.attemptDutchBuy(id, req.username());
        return updated ? ResponseEntity.ok(Map.of("success", true))
                       : ResponseEntity.status(409).body(Map.of("error", "Already bought or ended."));
    }
}

