package com.bourse.wealthwise.domain.services;

import com.bourse.wealthwise.domain.entity.account.User;
import com.bourse.wealthwise.domain.entity.action.ActionType;
import com.bourse.wealthwise.domain.entity.action.Buy;
import com.bourse.wealthwise.domain.entity.action.Deposit;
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
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
public class PortfolioValuationServiceTest {

    @Autowired
    private PortfolioValuationService valuationService;
    @Autowired
    private PortfolioRepository portfolioRepository;
    @Autowired
    private ActionRepository actionRepository;
    @Autowired
    private SecurityPriceRepository securityPriceRepository;

    private Portfolio portfolio;
    private Security foolad;

    @BeforeEach
    void setUp() {
        actionRepository.clear();
        portfolioRepository.clear();
        securityPriceRepository.clear();
        User user = User.builder().build();
        portfolio = new Portfolio("portfo-1", user, "myPortfo");
        portfolioRepository.save(portfolio);

        foolad = Security.builder()
                .isin("1234567890")
                .name("Foolad Mobarake")
                .symbol("Foolad")
                .securityType(SecurityType.STOCK)
                .build();
        securityPriceRepository.addPrice("1234567890", LocalDate.now(), 10.0);
    }

    @Test
    void portfolioWithBuyAction_shouldReturnCorrectHoldings() {
        Deposit deposit = Deposit.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(LocalDateTime.now().minusMinutes(2))
                .amount(BigInteger.valueOf(1000))
                .actionType(ActionType.DEPOSIT)
                .build();
        actionRepository.save(deposit);

        Buy buy = Buy.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(LocalDateTime.now().minusMinutes(1))
                .security(foolad)
                .volume(BigInteger.valueOf(50))
                .price(10)
                .totalValue(BigInteger.valueOf(500))
                .actionType(ActionType.BUY)
                .build();
        actionRepository.save(buy);

        var holdings = valuationService.getHoldingsAt(portfolio.getUuid(), LocalDateTime.now());

        assertEquals(1, holdings.size());
        assertEquals(foolad.getName(), holdings.get(0).getSecurity().getName());
        assertEquals(BigInteger.valueOf(50), holdings.get(0).getVolume());
        assertEquals(BigInteger.valueOf(500), holdings.get(0).getValue());
    }

    @Test
    void portfolioWithMultipleActionsAndSecurities_shouldReturnCorrectTotalValue() {
        Security s2 = Security.builder().isin("9876543210").name("S2").symbol("S2").securityType(SecurityType.STOCK).build();
        securityPriceRepository.addPrice(s2.getIsin(), LocalDate.now(), 20.0);

        Buy buy1 = Buy.builder().uuid(UUID.randomUUID().toString()).portfolio(portfolio).security(foolad)
                .volume(BigInteger.valueOf(50)).price(10).totalValue(BigInteger.valueOf(500)).actionType(ActionType.BUY)
                .datetime(LocalDateTime.now().minusMinutes(2)).build();
        Buy buy2 = Buy.builder().uuid(UUID.randomUUID().toString()).portfolio(portfolio).security(s2)
                .volume(BigInteger.valueOf(10)).price(20).totalValue(BigInteger.valueOf(200)).actionType(ActionType.BUY)
                .datetime(LocalDateTime.now().minusMinutes(1)).build();
        actionRepository.save(buy1);
        actionRepository.save(buy2);

        var holdings = valuationService.getHoldingsAt(portfolio.getUuid(), LocalDateTime.now());
        assertEquals(2, holdings.size());
        BigInteger totalValue = holdings.stream().map(h -> h.getValue()).reduce(BigInteger.ZERO, BigInteger::add);
        assertEquals(BigInteger.valueOf(700), totalValue); // 500 + 200
    }

}
