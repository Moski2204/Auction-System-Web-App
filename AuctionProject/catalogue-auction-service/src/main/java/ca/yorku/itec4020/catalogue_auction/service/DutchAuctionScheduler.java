package ca.yorku.itec4020.catalogue_auction.service;

import ca.yorku.itec4020.catalogue_auction.repository.CatalogueRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DutchAuctionScheduler {
    private static final Logger log = LoggerFactory.getLogger(DutchAuctionScheduler.class);
    private final CatalogueRepository repo;

    public DutchAuctionScheduler(CatalogueRepository repo) { this.repo = repo; }

    @Scheduled(fixedRate = 10_000)
    @Transactional
    public void tick() {
        int updated = repo.decrementDutchPrices();
        if (updated > 0) log.debug("Dutch decrement tick updated {} item(s)", updated);
    }
}

