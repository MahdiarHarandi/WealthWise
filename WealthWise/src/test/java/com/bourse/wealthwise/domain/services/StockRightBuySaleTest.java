package com.bourse.wealthwise.domain.services;

import com.bourse.wealthwise.domain.entity.account.User;
import com.bourse.wealthwise.domain.entity.action.ActionType;
import com.bourse.wealthwise.domain.entity.action.Buy;
import com.bourse.wealthwise.domain.entity.action.Sale;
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

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
public class StockRightBuySaleTest {

    @Autowired private PortfolioRepository portfolioRepository;
    @Autowired private ActionRepository actionRepository;
    @Autowired private SecurityPriceRepository securityPriceRepository;
    @Autowired private PortfolioValuationService valuationService;

    private Portfolio portfolio;
    private Security hFoolad;

    @BeforeEach
    void setUp() {
        actionRepository.clear();
        portfolioRepository.clear();
        securityPriceRepository.clear();

        portfolio = new Portfolio("rights-port-1", User.builder().build(), "RightsPort");
        portfolioRepository.save(portfolio);

        // حق‌تقدم
        hFoolad = Security.builder()
                .isin("IR-FOOLAD-0001-H")
                .name("Foolad Mobarake Right")
                .symbol("HFoolad")
                .securityType(SecurityType.STOCK_RIGHT)
                .build();

        // قیمت روز حق‌تقدم (برای ارزش‌گذاری)
        securityPriceRepository.addPrice(hFoolad.getIsin(), LocalDate.now(), 5.0);
    }

    @Test
    void buyRight_increasesHoldingsAndValue() {
        LocalDateTime tBuy = LocalDateTime.now().minusMinutes(2);

        // خرید 100 عدد حق‌تقدم @ قیمت 5 (totalValue=500)
        Buy buyRight = Buy.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(tBuy)
                .security(hFoolad)
                .volume(BigInteger.valueOf(100))
                .price(5)
                .totalValue(BigInteger.valueOf(500))
                .actionType(ActionType.BUY)
                .build();
        actionRepository.save(buyRight);

        var holdings = valuationService.getHoldingsAt(portfolio.getUuid(), LocalDateTime.now());
        assertEquals(1, holdings.size());
        assertEquals(hFoolad.getSymbol(), holdings.get(0).getSecurity().getSymbol());
        assertEquals(BigInteger.valueOf(100), holdings.get(0).getVolume());
        // ارزش = 100 * 5
        assertEquals(BigInteger.valueOf(500), holdings.get(0).getValue());
    }

    @Test
    void buyThenSellRight_updatesHoldingsCorrectly() {
        LocalDateTime tBuy = LocalDateTime.now().minusMinutes(3);
        LocalDateTime tSell = LocalDateTime.now().minusMinutes(1);

        // خرید 100
        Buy buyRight = Buy.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(tBuy)
                .security(hFoolad)
                .volume(BigInteger.valueOf(100))
                .price(5)
                .totalValue(BigInteger.valueOf(500))
                .actionType(ActionType.BUY)
                .build();
        actionRepository.save(buyRight);

        // فروش 40 از آن
        Sale sellRight = Sale.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(tSell)
                .security(hFoolad)
                .volume(BigInteger.valueOf(40))
                .price(5)
                .totalValue(BigInteger.valueOf(200))
                .actionType(ActionType.SALE)
                .build();
        actionRepository.save(sellRight);

        var holdings = valuationService.getHoldingsAt(portfolio.getUuid(), LocalDateTime.now());
        assertEquals(1, holdings.size());
        assertEquals(hFoolad.getSymbol(), holdings.get(0).getSecurity().getSymbol());
        assertEquals(BigInteger.valueOf(60), holdings.get(0).getVolume()); // 100 - 40
        // ارزش = 60 * 5
        assertEquals(BigInteger.valueOf(300), holdings.get(0).getValue());
    }

    @Test
    void fullSell_removesRightFromHoldings() {
        LocalDateTime tBuy = LocalDateTime.now().minusMinutes(3);
        LocalDateTime tSell = LocalDateTime.now().minusMinutes(1);

        // خرید 50
        Buy buyRight = Buy.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(tBuy)
                .security(hFoolad)
                .volume(BigInteger.valueOf(50))
                .price(5)
                .totalValue(BigInteger.valueOf(250))
                .actionType(ActionType.BUY)
                .build();
        actionRepository.save(buyRight);

        // فروش کل 50
        Sale sellRightAll = Sale.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(tSell)
                .security(hFoolad)
                .volume(BigInteger.valueOf(50))
                .price(5)
                .totalValue(BigInteger.valueOf(250))
                .actionType(ActionType.SALE)
                .build();
        actionRepository.save(sellRightAll);

        var holdings = valuationService.getHoldingsAt(portfolio.getUuid(), LocalDateTime.now());
        // چون حجم نهایی صفر است، طبق کدت، از خروجی حذف می‌شود
        assertEquals(0, holdings.size());
    }
}
