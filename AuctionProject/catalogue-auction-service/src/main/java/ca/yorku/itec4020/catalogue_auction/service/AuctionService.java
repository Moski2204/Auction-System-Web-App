package ca.yorku.itec4020.catalogue_auction.service;

import ca.yorku.itec4020.catalogue_auction.entity.AuctionType;
import ca.yorku.itec4020.catalogue_auction.entity.CatalogueItem;
import ca.yorku.itec4020.catalogue_auction.repository.CatalogueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class AuctionService {
    private final CatalogueRepository repo;
    public AuctionService(CatalogueRepository repo) { this.repo = repo; }

    public Optional<CatalogueItem> findById(Long id) { return repo.findById(id); }

    public Optional<Map<String, Object>> buildStatus(Long id) {
        Optional<CatalogueItem> opt = repo.findById(id);
        if (opt.isEmpty()) return Optional.empty();
        CatalogueItem it = opt.get();
        Map<String, Object> out = new HashMap<>();
        out.put("id", it.getId());
        out.put("currentPrice", it.getCurrentPrice());
        out.put("highestBidder", it.getHighestBidder());
        out.put("active", it.isActive());
        out.put("ended", hasEnded(it));
        return Optional.of(out);
    }

    public boolean hasEnded(CatalogueItem item) {
        return item.getEndTime() != null && item.getEndTime().isBefore(Instant.now());
    }

    public void bestEffortDeactivateIfEnded(CatalogueItem item) {
        if (hasEnded(item) && item.isActive()) item.setActive(false);
    }

    public Optional<String> validateForwardBid(CatalogueItem item, int amount) {
        if (item.getAuctionType() != AuctionType.FORWARD) return Optional.of("Bidding is only for FORWARD auctions.");
        if (!item.isActive()) return Optional.of("This auction is inactive.");
        if (hasEnded(item)) return Optional.of("This auction has already ended.");
        if (amount <= item.getCurrentPrice()) return Optional.of("Your bid must be higher than the current price.");
        return Optional.empty();
    }

    public Optional<String> validateDutchBuy(CatalogueItem item) {
        if (item.getAuctionType() != AuctionType.DUTCH) return Optional.of("Buy Now is only for DUTCH auctions.");
        if (!item.isActive()) return Optional.of("This auction is inactive.");
        if (hasEnded(item)) return Optional.of("This auction has already ended.");
        return Optional.empty();
    }

    @Transactional
    public boolean attemptForwardBid(Long id, int amount, String username) {
        Optional<CatalogueItem> opt = repo.findById(id);
        if (opt.isEmpty()) {
            return false;
        }
        CatalogueItem item = opt.get();
        // Assume validation already performed by caller; double-check type
        if (item.getAuctionType() != AuctionType.FORWARD) {
            return false;
        }
        item.setCurrentPrice(amount);
        item.setHighestBidder(username);
        repo.save(item);
        return true;
    }

    @Transactional
    public boolean attemptDutchBuy(Long id, String username) {
        Optional<CatalogueItem> opt = repo.findById(id);
        if (opt.isEmpty()) {
            return false;
        }
        CatalogueItem item = opt.get();
        if (item.getAuctionType() != AuctionType.DUTCH) {
            return false;
        }
        if (!item.isActive() || hasEnded(item)) {
            return false;
        }
        item.setActive(false);
        item.setHighestBidder(username);
        item.setEndTime(Instant.now());
        repo.save(item);
        return true;
    }
}
