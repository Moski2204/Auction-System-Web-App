package ca.yorku.itec4020.catalogue_auction.repository;

import ca.yorku.itec4020.catalogue_auction.entity.CatalogueItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CatalogueRepository extends JpaRepository<CatalogueItem, Long> {

    List<CatalogueItem> findByItemNameContainingIgnoreCase(String itemName);

    List<CatalogueItem> findByActiveTrue();

    @Modifying
    @Query(value = """
        UPDATE catalogue_items
           SET current_price = :newPrice,
               highest_bidder = :username
         WHERE id = :id
           AND auction_type = 'FORWARD'
           AND active = TRUE
           AND end_time > CURRENT_TIMESTAMP
           AND current_price < :newPrice
        """, nativeQuery = true)
    int attemptForwardBid(@Param("id") Long id,
                          @Param("newPrice") int newPrice,
                          @Param("username") String username);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
        UPDATE catalogue_items
           SET active = FALSE,
               highest_bidder = :username,
               end_time = CURRENT_TIMESTAMP
         WHERE id = :id
           AND auction_type = 'DUTCH'
           AND active = TRUE
           AND end_time > CURRENT_TIMESTAMP
        """, nativeQuery = true)
    int attemptDutchBuy(@Param("id") Long id,
                        @Param("username") String username);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
        UPDATE catalogue_items
           SET current_price = CASE
                                 WHEN FLOOR(current_price * 0.9) < reserve_price
                                   THEN reserve_price
                                 ELSE CAST(FLOOR(current_price * 0.9) AS INT)
                               END
         WHERE auction_type = 'DUTCH'
           AND active = TRUE
           AND end_time > CURRENT_TIMESTAMP
           AND current_price > reserve_price
        """, nativeQuery = true)
    int decrementDutchPrices();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
        UPDATE catalogue_items
           SET active = FALSE
         WHERE active = TRUE
           AND end_time <= CURRENT_TIMESTAMP
        """, nativeQuery = true)
    int deactivateExpiredAuctions();
}
