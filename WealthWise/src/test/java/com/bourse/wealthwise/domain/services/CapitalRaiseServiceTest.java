package com.bourse.wealthwise.domain.services;

import com.bourse.wealthwise.domain.entity.account.User;
import com.bourse.wealthwise.domain.entity.action.ActionType;
import com.bourse.wealthwise.domain.entity.action.Buy;
import com.bourse.wealthwise.domain.entity.portfolio.Portfolio;
import com.bourse.wealthwise.domain.entity.security.Security;
import com.bourse.wealthwise.domain.entity.security.SecurityType;
import com.bourse.wealthwise.repository.ActionRepository;
import com.bourse.wealthwise.repository.PortfolioRepository;
import com.bourse.wealthwise.repository.SecurityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
public class CapitalRaiseServiceTest {

    @Autowired private CapitalRaiseService capitalRaiseService;
    @Autowired private PortfolioRepository portfolioRepository;
    @Autowired private ActionRepository actionRepository;
    @Autowired private SecurityRepository securityRepository;
    @Autowired private PortfolioValuationService valuationService;

    private Security foolad;
    private Security hFoolad;

    private Portfolio p1, p2, p3;

    @BeforeEach
    void setUp() {
        actionRepository.clear();
        securityRepository.clear();
        portfolioRepository.clear();
        foolad = Security.builder()
                .isin("IR-FOOLAD-0001")
                .name("Foolad Mobarake")
                .symbol("Foolad")
                .securityType(SecurityType.STOCK)
                .build();

        hFoolad = Security.builder()
                .isin("IR-FOOLAD-0001-H")
                .name("Foolad Mobarake Right")
                .symbol("HFoolad")
                .securityType(SecurityType.STOCK_RIGHT)
                .build();

        securityRepository.clear();
        securityRepository.addSecurity(foolad);
        securityRepository.addSecurity(hFoolad);

        // portfolios
        p1 = new Portfolio("p1", User.builder().build(), "P1");
        p2 = new Portfolio("p2", User.builder().build(), "P2");
        p3 = new Portfolio("p3", User.builder().build(), "P3");
        portfolioRepository.save(p1);
        portfolioRepository.save(p2);
        portfolioRepository.save(p3);

        // buy base shares for p1 and p2
        LocalDateTime t0 = LocalDateTime.now().minusMinutes(5);

        Buy b1 = Buy.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(p1)
                .datetime(t0)
                .security(foolad)
                .volume(BigInteger.valueOf(100))
                .price(10)
                .totalValue(BigInteger.valueOf(1000))
                .actionType(ActionType.BUY)
                .build();

        Buy b2 = Buy.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(p2)
                .datetime(t0)
                .security(foolad)
                .volume(BigInteger.valueOf(200))
                .price(10)
                .totalValue(BigInteger.valueOf(2000))
                .actionType(ActionType.BUY)
                .build();

        actionRepository.save(b1);
        actionRepository.save(b2);
    }

    @Test
    void capitalRaise_shouldAllocateRightsByFloorOfRatio() {
        LocalDateTime t1 = LocalDateTime.now().minusMinutes(1);

        // apply 0.5 ratio
        capitalRaiseService.applyCapitalRaise("Foolad", new BigDecimal("0.5"), t1);

        // check holdings
        var h1 = valuationService.getHoldingsAt(p1.getUuid(), LocalDateTime.now());
        var h2 = valuationService.getHoldingsAt(p2.getUuid(), LocalDateTime.now());
        var h3 = valuationService.getHoldingsAt(p3.getUuid(), LocalDateTime.now());

        // volumes for HFoolad
        BigInteger v1 = h1.stream()
                .filter(v -> "HFoolad".equals(v.getSecurity().getSymbol()))
                .map(v -> v.getVolume()).findFirst().orElse(BigInteger.ZERO);

        BigInteger v2 = h2.stream()
                .filter(v -> "HFoolad".equals(v.getSecurity().getSymbol()))
                .map(v -> v.getVolume()).findFirst().orElse(BigInteger.ZERO);

        BigInteger v3 = h3.stream()
                .filter(v -> "HFoolad".equals(v.getSecurity().getSymbol()))
                .map(v -> v.getVolume()).findFirst().orElse(BigInteger.ZERO);

        assertEquals(BigInteger.valueOf(50), v1);  // 100 * 0.5
        assertEquals(BigInteger.valueOf(100), v2); // 200 * 0.5
        assertEquals(BigInteger.ZERO, v3);
    }

    @Test
    void capitalRaise_withRatioZero_shouldAllocateNoRights() {
        LocalDateTime t1 = LocalDateTime.now();
        capitalRaiseService.applyCapitalRaise("Foolad", BigDecimal.ZERO, t1);

        var h1 = valuationService.getHoldingsAt(p1.getUuid(), t1);
        BigInteger v1 = h1.stream().filter(v -> "HFoolad".equals(v.getSecurity().getSymbol()))
                .map(v -> v.getVolume()).findFirst().orElse(BigInteger.ZERO);
        assertEquals(BigInteger.ZERO, v1);
    }
}
