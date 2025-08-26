package com.bourse.wealthwise.domain.services;

import com.bourse.wealthwise.domain.entity.action.*;
import com.bourse.wealthwise.domain.entity.portfolio.Portfolio;
import com.bourse.wealthwise.domain.entity.security.Security;
import com.bourse.wealthwise.repository.ActionRepository;
import com.bourse.wealthwise.repository.PortfolioRepository;
import com.bourse.wealthwise.repository.SecurityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StockRightUsageService {

    private static final int COST_PER_SHARE = 100;

    private final ActionRepository actionRepository;
    private final PortfolioRepository portfolioRepository;
    private final SecurityRepository securityRepository;

    public void useRights(String portfolioId, String baseSymbol, BigInteger amount, LocalDateTime when) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        Portfolio portfolio = portfolioRepository.findById(portfolioId)
                .orElseThrow(() -> new IllegalArgumentException("Portfolio not found"));

        Security base = securityRepository.findSecurityBySymbol(baseSymbol);
        if (base == null) throw new IllegalArgumentException("Base security not found: " + baseSymbol);

        Security right = securityRepository.findSecurityBySymbol("H" + baseSymbol);
        if (right == null) throw new IllegalArgumentException("Right security not found: H" + baseSymbol);

        StockRightUsage usage = StockRightUsage.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(when)
                .actor(Actor.MANUAL)
                .baseSecurity(base)
                .rightSecurity(right)
                .volume(amount)
                .costPerShare(COST_PER_SHARE)
                .actionType(ActionType.STOCK_RIGHT_USAGE)
                .build();

        actionRepository.save(usage);

        BigInteger cashOut = amount.multiply(BigInteger.valueOf(COST_PER_SHARE));
        Withdrawal withdrawal = Withdrawal.builder()
                .uuid(UUID.randomUUID().toString())
                .portfolio(portfolio)
                .datetime(when)
                .amount(cashOut)
                .actionType(ActionType.WITHDRAWAL)
                .build();

        actionRepository.save(withdrawal);
    }
}
