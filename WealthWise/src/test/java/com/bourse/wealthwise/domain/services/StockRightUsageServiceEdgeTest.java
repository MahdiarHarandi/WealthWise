package com.bourse.wealthwise.domain.services;

import com.bourse.wealthwise.domain.entity.account.User;
import com.bourse.wealthwise.domain.entity.action.ActionType;
import com.bourse.wealthwise.domain.entity.portfolio.Portfolio;
import com.bourse.wealthwise.domain.entity.security.Security;
import com.bourse.wealthwise.repository.ActionRepository;
import com.bourse.wealthwise.repository.PortfolioRepository;
import com.bourse.wealthwise.repository.SecurityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigInteger;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
public class StockRightUsageServiceEdgeTest {

    @Autowired private StockRightUsageService usageService;
    @Autowired private PortfolioRepository portfolioRepository;
    @Autowired private SecurityRepository securityRepository;
    @Autowired private ActionRepository actionRepository;

    private Portfolio portfolio;
    private Security base;
    private Security right;

    @BeforeEach
    void setUp() {
        actionRepository.clear();
        portfolioRepository.clear();
        securityRepository.clear();

        portfolio = new Portfolio("pf-rights", User.builder().build(), "RightsPF");
        portfolioRepository.save(portfolio);

        base = Security.builder().isin("B123").symbol("BSEC").name("Base Security").build();
        right = Security.builder().isin("R123").symbol("HBSEC").name("Right Security").build();
        securityRepository.addSecurity(base);
        securityRepository.addSecurity(right);
    }

    @Test
    void usingZeroOrNegativeAmount_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
                usageService.useRights(portfolio.getUuid(), base.getSymbol(), BigInteger.ZERO, LocalDateTime.now())
        );
        assertThrows(IllegalArgumentException.class, () ->
                usageService.useRights(portfolio.getUuid(), base.getSymbol(), BigInteger.valueOf(-5), LocalDateTime.now())
        );
    }

    @Test
    void usingUnknownPortfolio_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
                usageService.useRights("unknown-portfolio", base.getSymbol(), BigInteger.ONE, LocalDateTime.now())
        );
    }

    @Test
    void usingUnknownBaseSecurity_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
                usageService.useRights(portfolio.getUuid(), "UNKNOWN", BigInteger.ONE, LocalDateTime.now())
        );
    }

    @Test
    void missingRightSecurity_shouldThrow() {
        securityRepository.clear();
        securityRepository.addSecurity(base);

        assertThrows(IllegalArgumentException.class, () ->
                usageService.useRights(portfolio.getUuid(), base.getSymbol(), BigInteger.ONE, LocalDateTime.now())
        );
    }
}
