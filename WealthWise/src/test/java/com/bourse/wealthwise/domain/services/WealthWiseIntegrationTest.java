package com.bourse.wealthwise.domain.services;

import com.bourse.wealthwise.domain.entity.account.User;
import com.bourse.wealthwise.domain.entity.action.*;
import com.bourse.wealthwise.domain.entity.portfolio.Portfolio;
import com.bourse.wealthwise.domain.entity.security.Security;
import com.bourse.wealthwise.domain.entity.security.SecurityType;
import com.bourse.wealthwise.repository.ActionRepository;
import com.bourse.wealthwise.repository.PortfolioRepository;
import com.bourse.wealthwise.repository.SecurityPriceRepository;
import com.bourse.wealthwise.repository.SecurityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class WealthWiseIntegrationTest {

    @Autowired private ActionRepository actionRepository;
    @Autowired private PortfolioRepository portfolioRepository;
    @Autowired private SecurityRepository securityRepository;
    @Autowired private SecurityPriceRepository securityPriceRepository;

    @Autowired private CapitalRaiseService capitalRaiseService;
    @Autowired private StockRightUsageService stockRightUsageService;
    @Autowired private PortfolioValuationService valuationService;
    @Autowired private BalanceActionService balanceActionService;

    private Portfolio portfolio;
    private Security base;
    private Security right;

    @BeforeEach
    void setUp() {
        actionRepository.clear();
        portfolioRepository.clear();
        securityRepository.clear();
        securityPriceRepository.clear();

        portfolio = new Portfolio("pf-integ-1", User.builder().build(), "IntegrationPF");
        portfolioRepository.save(portfolio);

        base = Security.builder()
                .isin("ISIN-FOOLAD-1")
                .symbol("Foolad")
                .name("Foolad Mobarake")
                .securityType(SecurityType.STOCK)
                .build();

        right = Security.builder()
                .isin("ISIN-HFOOLAD-1")
                .symbol("HFoolad")
                .name("HFoolad Right")
                .securityType(SecurityType.STOCK_RIGHT)
                .build();

        securityRepository.addSecurity(base);
        securityRepository.addSecurity(right);

        securityPriceRepository.addPrice(base.getIsin(), LocalDate.now(), 10.0);
        securityPriceRepository.addPrice(right.getIsin(), LocalDate.now(), 5.0);
    }

    @Test
    void endToEnd_DepositBuyCapitalRaiseUseRights_shouldProduceExpectedHoldingsAndBalance() {
        LocalDateTime t0 = LocalDateTime.now().minusMinutes(10);

        Deposit deposit = Deposit.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(t0)
                .amount(BigInteger.valueOf(100_000)) // 100,000 currency units
                .actionType(ActionType.DEPOSIT)
                .build();
        actionRepository.save(deposit);

        LocalDateTime buyTime = t0.plusMinutes(1);
        Buy buy = Buy.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(buyTime)
                .security(base)
                .volume(BigInteger.valueOf(100))
                .price(10)
                .totalValue(BigInteger.valueOf(1000))
                .actionType(ActionType.BUY)
                .build();
        actionRepository.save(buy);

        BigInteger balAfterBuy = balanceActionService.getBalanceForPortfolio(
                portfolio.getUuid(), LocalDateTime.now());
        assertEquals(BigInteger.valueOf(100_000 - 1000), balAfterBuy);

        LocalDateTime crTime = buyTime.plusMinutes(2);
        capitalRaiseService.applyCapitalRaise("Foolad", new BigDecimal("0.5"), crTime);

        var holdingsAfterCR = valuationService.getHoldingsAt(portfolio.getUuid(), LocalDateTime.now());
        BigInteger hfVolume = holdingsAfterCR.stream()
                .filter(h -> h.getSecurity().getSymbol().equals("HFoolad"))
                .map(h -> h.getVolume())
                .findFirst().orElse(BigInteger.ZERO);
        assertEquals(BigInteger.valueOf(50), hfVolume, "HFoolad should be 50 after capital raise");

        BigInteger amountToUse = BigInteger.valueOf(20);
        LocalDateTime useTime = crTime.plusMinutes(1);
        stockRightUsageService.useRights(portfolio.getUuid(), "Foolad", amountToUse, useTime);

        var holdingsAfterUse = valuationService.getHoldingsAt(portfolio.getUuid(), LocalDateTime.now());
        BigInteger fooladVol = holdingsAfterUse.stream()
                .filter(h -> h.getSecurity().getSymbol().equals("Foolad"))
                .map(h -> h.getVolume())
                .findFirst().orElse(BigInteger.ZERO);
        BigInteger hfAfter = holdingsAfterUse.stream()
                .filter(h -> h.getSecurity().getSymbol().equals("HFoolad"))
                .map(h -> h.getVolume())
                .findFirst().orElse(BigInteger.ZERO);

        assertEquals(BigInteger.valueOf(120), fooladVol, "Foolad volume should increase by used rights");
        assertEquals(BigInteger.valueOf(30), hfAfter, "HFoolad volume should decrease by used rights");

        BigInteger expectedBalance = BigInteger.valueOf(100_000)
                .subtract(BigInteger.valueOf(1000)) // buy
                .subtract(amountToUse.multiply(BigInteger.valueOf(100))); // conversion cost per share = 100

        BigInteger actualBalance = balanceActionService.getBalanceForPortfolio(
                portfolio.getUuid(), LocalDateTime.now().plusMinutes(1));
        assertEquals(expectedBalance, actualBalance, "Final cash balance must match deposit - buy - conversion cost");
    }
}
