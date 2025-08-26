package com.bourse.wealthwise.domain.services;

import com.bourse.wealthwise.domain.entity.account.User;
import com.bourse.wealthwise.domain.entity.action.*;
import com.bourse.wealthwise.domain.entity.action.utils.ActionDescriptionVisitor;
import com.bourse.wealthwise.domain.entity.action.utils.ActionVisitor;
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
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
public class PortfolioActionServiceTest {

    @Autowired
    private PortfolioActionService portfolioActionService;
    @Autowired
    private PortfolioRepository portfolioRepository;
    @Autowired
    private ActionRepository actionRepository;
    @Autowired
    private SecurityRepository securityRepository;

    private final ActionVisitor visitor = new ActionDescriptionVisitor();

    private Security testSecurity;

    @BeforeEach
    public void setUp() {
        User user = User.builder().build();

        Portfolio a = new Portfolio("21e42b92-cef6-453f-9e52-fa76b1d830f6",
                user,
                "first_portfo");
        Portfolio b = new Portfolio("22e42b92-cef6-453f-9e52-fa76b1d830f6",
                user,
                "second_portfo");

        portfolioRepository.save(a);
        portfolioRepository.save(b);

        testSecurity = Security.builder()
                .isin("IRTEST0001")
                .symbol("TST")
                .name("TestCo")
                .build();
        securityRepository.addSecurity(testSecurity);
    }

    @Test
    public void somePortfoliosExist_lookForPortfolioWithWrongID_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> {
            portfolioActionService.getActionsForPortfolio(UUID.randomUUID().toString(), LocalDateTime.now());
        });
    }

    @Test
    public void somePortfoliosExist_lookForPortfolioWithNoActions_portfolioFound() {
        assertEquals(portfolioActionService.getActionsForPortfolio(
                        "22e42b92-cef6-453f-9e52-fa76b1d830f6",
                        LocalDateTime.now()),
                List.of());
    }

    @Test
    public void somePortfoliosExist_lookForPortfolioWithActions_portfolioFound() {
        Portfolio newPortfo = new Portfolio("23e42b92-cef6-453f-9e52-fa76b1d830f6",
                User.builder().build(),
                "new_portfo");
        portfolioRepository.save(newPortfo);

        LocalDateTime fixedTime = LocalDateTime.of(2025, 8, 25, 10, 50);

        Buy buy = Buy.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(newPortfo)
                .security(testSecurity)
                .datetime(fixedTime)
                .volume(BigInteger.TEN)
                .price(1)
                .totalValue(BigInteger.TEN)
                .actor(Actor.MANUAL)
                .actionType(ActionType.BUY)
                .build();

        actionRepository.save(buy);

        assertEquals(
                List.of("[2025-08-25 10:50] Bought 10 of TST @ 1/unit (Total: 10)"),
                portfolioActionService.getActionsForPortfolio(newPortfo.getUuid(), fixedTime.plusMinutes(1))
        );
    }

}
