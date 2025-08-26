package com.bourse.wealthwise.domain.services;

import com.bourse.wealthwise.domain.entity.account.User;
import com.bourse.wealthwise.domain.entity.action.*;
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
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
public class StockRightUsageServiceTest {

    @Autowired
    private StockRightUsageService stockRightUsageService;
    @Autowired
    private PortfolioRepository portfolioRepository;
    @Autowired
    private SecurityRepository securityRepository;
    @Autowired
    private ActionRepository actionRepository;

    private Portfolio portfolio;
    private Security baseSecurity;
    private Security rightSecurity;

    @BeforeEach
    void setUp() {
        actionRepository.clear();
        portfolioRepository.clear();
        securityRepository.clear();

        User user = User.builder().build();
        portfolio = new Portfolio("portfolio-1", user, "MyPortfolio");
        portfolioRepository.save(portfolio);

        baseSecurity = Security.builder()
                .isin("BASE123")
                .symbol("FOOLAD")
                .name("Foolad Mobarake")
                .build();

        rightSecurity = Security.builder()
                .isin("RIGHT123")
                .symbol("HFOOLAD")
                .name("Foolad Right")
                .build();

        securityRepository.addSecurity(baseSecurity);
        securityRepository.addSecurity(rightSecurity);

        Deposit initialDeposit = Deposit.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(LocalDateTime.now().minusMinutes(5))
                .amount(BigInteger.valueOf(1_000_000))
                .actionType(ActionType.DEPOSIT)
                .build();
        actionRepository.save(initialDeposit);

        StockRightUsage initialRights = StockRightUsage.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(LocalDateTime.now().minusMinutes(4))
                .actor(Actor.MANUAL)
                .baseSecurity(rightSecurity)
                .rightSecurity(rightSecurity)
                .volume(BigInteger.valueOf(500))
                .costPerShare(100)
                .actionType(ActionType.STOCK_RIGHT_USAGE)
                .build();
        actionRepository.save(initialRights);
    }

    @Test
    void useRights_convertsRightToStock_andDebitsCash() {
        BigInteger amount = BigInteger.valueOf(120);
        LocalDateTime when = LocalDateTime.now();

        StockRightUsage initialRight = StockRightUsage.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(when.minusMinutes(1))
                .actor(Actor.MANUAL)
                .baseSecurity(baseSecurity)
                .rightSecurity(rightSecurity)
                .volume(BigInteger.valueOf(500))
                .costPerShare(100)
                .actionType(ActionType.STOCK_RIGHT_USAGE)
                .build();
        actionRepository.save(initialRight);

        stockRightUsageService.useRights(portfolio.getUuid(), baseSecurity.getSymbol(), amount, when);

        StockRightUsage usage = actionRepository.findAllActionsOf(portfolio.getUuid()).stream()
                .filter(a -> a instanceof StockRightUsage s && s.getDatetime().isEqual(when))
                .map(a -> (StockRightUsage) a)
                .findFirst()
                .orElseThrow(() -> new AssertionError("StockRightUsage action not found"));

        boolean baseAdded = usage.getSecurityChanges().stream()
                .anyMatch(sc -> sc.getSecurity().getSymbol().equals(baseSecurity.getSymbol())
                        && sc.getVolumeChange().equals(amount));

        boolean rightSubtracted = usage.getSecurityChanges().stream()
                .anyMatch(sc -> sc.getSecurity().getSymbol().equals(rightSecurity.getSymbol())
                        && sc.getVolumeChange().equals(amount.negate()));

        assertTrue(baseAdded, "Base shares should be added");
        assertTrue(rightSubtracted, "Right shares should be subtracted");

        Withdrawal withdrawal = actionRepository.findAllActionsOf(portfolio.getUuid()).stream()
                .filter(a -> a instanceof Withdrawal && a.getDatetime().isEqual(when))
                .map(a -> (Withdrawal) a)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Withdrawal action not found"));

        BigInteger expectedCashOut = amount.multiply(BigInteger.valueOf(100)); // COST_PER_SHARE
        assertEquals(expectedCashOut, withdrawal.getAmount(), "Cash withdrawal should match total cost");
    }

}
