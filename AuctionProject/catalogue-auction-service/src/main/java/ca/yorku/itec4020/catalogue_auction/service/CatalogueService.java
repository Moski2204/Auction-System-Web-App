package ca.yorku.itec4020.catalogue_auction.service;

import ca.yorku.itec4020.catalogue_auction.entity.CatalogueItem;
import ca.yorku.itec4020.catalogue_auction.repository.CatalogueRepository;
import ca.yorku.itec4020.catalogue_auction.web.dto.CreateItemRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

@Service
public class CatalogueService {
    private final CatalogueRepository repo;
    public CatalogueService(CatalogueRepository repo) { this.repo = repo; }

    @Transactional
    public List<CatalogueItem> getAllItems() {
        repo.deactivateExpiredAuctions();
        return repo.findAll();
    }

    public List<CatalogueItem> searchItems(String name) {
        return repo.findByItemNameContainingIgnoreCase(name);
    }

    public CatalogueItem create(CreateItemRequest req, Long sellerId) {
        Instant end = req.endTime().atZone(ZoneId.systemDefault()).toInstant();
        CatalogueItem item = CatalogueItem.builder()
                .itemName(req.itemName())
                .itemDescription(req.itemDescription())
                .startingPrice(req.startingPrice())
                .currentPrice(req.startingPrice())
                .reservePrice(req.reservePrice())
                .auctionType(req.auctionType())
                .endTime(end)
                .active(true)
                .sellerId(sellerId)
                .build();
        return repo.save(item);
    }

    public void updateDutchPrice(Long id, int newPrice, Long sellerId) {
        CatalogueItem item = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Item not found"));
        if (item.getSellerId() == null || !item.getSellerId().equals(sellerId))
            throw new SecurityException("Only the seller can update this item.");
        if (item.getAuctionType() == null || item.getAuctionType().name().equalsIgnoreCase("FORWARD"))
            throw new IllegalStateException("Price can only be updated for DUTCH auctions.");
        if (newPrice <= 0 || newPrice >= item.getCurrentPrice())
            throw new IllegalArgumentException("New price must be lower than the current price.");
        if (newPrice < item.getReservePrice())
            throw new IllegalArgumentException("New price cannot be below the reserve price.");
        item.setCurrentPrice(newPrice);
        repo.save(item);
    }
}

