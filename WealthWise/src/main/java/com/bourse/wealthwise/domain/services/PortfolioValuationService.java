package com.bourse.wealthwise.domain.services;

import com.bourse.wealthwise.domain.entity.action.BaseAction;
import com.bourse.wealthwise.domain.entity.security.Security;
import com.bourse.wealthwise.domain.entity.security.SecurityChange;
import com.bourse.wealthwise.domain.services.dto.PortfolioHoldingView;
import com.bourse.wealthwise.repository.ActionRepository;
import com.bourse.wealthwise.repository.PortfolioRepository;
import com.bourse.wealthwise.repository.SecurityPriceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PortfolioValuationService {

    private final ActionRepository actionRepository;
    private final PortfolioRepository portfolioRepository;
    private final SecurityPriceRepository securityPriceRepository;

    public List<PortfolioHoldingView> getHoldingsAt(String portfolioId, LocalDateTime dateTime) {
        var portfolio = portfolioRepository.findById(portfolioId)
                .orElseThrow(() -> new IllegalArgumentException("Portfolio not found"));

        List<BaseAction> actions = actionRepository.findAllActionsOf(portfolio.getUuid()).stream()
                .filter(action -> action.getDatetime() != null &&
                        !action.getDatetime().isAfter(dateTime))
                .toList();

        Map<Security, BigInteger> volumeBySecurity = new HashMap<>();
        for (BaseAction action : actions) {
            for (SecurityChange change : action.getSecurityChanges()) {
                Security sec = change.getSecurity();
                volumeBySecurity.merge(sec,
                        change.getVolumeChange(),
                        BigInteger::add);
            }
        }

        volumeBySecurity.entrySet().removeIf(e ->
                e.getValue() == null || e.getValue().signum() <= 0
        );

        return volumeBySecurity.entrySet().stream()
                .map(entry -> {
                    Security security = entry.getKey();
                    BigInteger volume = entry.getValue();

                    double price = securityPriceRepository
                            .getPrice(security.getIsin(), dateTime.toLocalDate())
                            .orElse(0.0);

                    BigInteger value = BigDecimal.valueOf(price)
                            .multiply(new BigDecimal(volume))
                            .toBigInteger();

                    return new PortfolioHoldingView(security, volume, value);
                })
                .sorted(Comparator.comparing(o -> o.getSecurity().getName()))
                .collect(Collectors.toList());
    }
}
