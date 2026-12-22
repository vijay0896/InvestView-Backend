package com.investview.portfolio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for managing user stock holdings.
 */
public interface PortfolioHoldingRepository extends JpaRepository<PortfolioHolding, UUID> {

    List<PortfolioHolding> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<PortfolioHolding> findByIdAndUserId(UUID id, UUID userId);

    boolean existsByUserIdAndSymbol(UUID userId, String symbol);

    @Query("SELECT DISTINCT h.symbol FROM PortfolioHolding h")
    List<String> findDistinctSymbols();
}
