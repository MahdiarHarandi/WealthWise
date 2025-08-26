package com.bourse.wealthwise.domain.services;

import com.bourse.wealthwise.domain.entity.account.User;
import com.bourse.wealthwise.domain.entity.action.*;
import com.bourse.wealthwise.domain.entity.portfolio.Portfolio;
import com.bourse.wealthwise.domain.entity.security.Security;
import com.bourse.wealthwise.domain.entity.security.SecurityType;
import com.bourse.wealthwise.repository.ActionRepository;
import com.bourse.wealthwise.repository.PortfolioRepository;
import com.bourse.wealthwise.repository.SecurityPriceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class PortfolioValuationServiceEdgeTest {

    @Autowired private PortfolioValuationService valuationService;
    @Autowired private PortfolioRepository portfolioRepository;
    @Autowired private ActionRepository actionRepository;
    @Autowired private SecurityPriceRepository priceRepository;

    private Portfolio portfolio;
    private Security sec;

    @BeforeEach
    void setUp() {
        actionRepository.clear();
        portfolioRepository.clear();
        priceRepository.clear();

        portfolio = new Portfolio("pf-test", User.builder().build(), "TestPF");
        portfolioRepository.save(portfolio);

        sec = Security.builder()
                .isin("SEC-1")
                .name("TestSecurity")
                .symbol("TST")
                .securityType(SecurityType.STOCK)
                .build();
        priceRepository.addPrice("SEC-1", LocalDate.now(), 10.0);
    }

    @Test
    void noActions_returnsEmptyHoldings() {
        var holdings = valuationService.getHoldingsAt(portfolio.getUuid(), LocalDateTime.now());
        assertTrue(holdings.isEmpty());
    }

    @Test
    void holdingsWithZeroVolume_shouldBeFilteredOut() {
        Buy buy = Buy.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .security(sec)
                .datetime(LocalDateTime.now().minusMinutes(2))
                .volume(BigInteger.valueOf(10))
                .price(10)
                .totalValue(BigInteger.valueOf(100))
                .actionType(ActionType.BUY)
                .build();

        Sale sale = Sale.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .security(sec)
                .datetime(LocalDateTime.now().minusMinutes(1))
                .volume(BigInteger.valueOf(10))
                .price(10)
                .totalValue(BigInteger.valueOf(100))
                .actionType(ActionType.SALE)
                .build();

        actionRepository.save(buy);
        actionRepository.save(sale);

        var holdings = valuationService.getHoldingsAt(portfolio.getUuid(), LocalDateTime.now());
        assertTrue(holdings.isEmpty(), "Zero-volume securities should not appear in holdings");
    }

    @Test
    void missingPrice_defaultsToZeroValue() {
        priceRepository.clear();
        Buy buy = Buy.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .security(sec)
                .datetime(LocalDateTime.now())
                .volume(BigInteger.valueOf(5))
                .price(10)
                .totalValue(BigInteger.valueOf(50))
                .actionType(ActionType.BUY)
                .build();

        actionRepository.save(buy);

        var holdings = valuationService.getHoldingsAt(portfolio.getUuid(), LocalDateTime.now());
        assertEquals(BigInteger.ZERO, holdings.get(0).getValue(), "If no price found, value must be 0");
    }
}
