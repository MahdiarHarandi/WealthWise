package com.bourse.wealthwise.infrastructure.messaging;

import com.bourse.wealthwise.domain.services.CapitalRaiseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class CapitalRaiseMessageConsumer {

    private final CapitalRaiseService capitalRaiseService;

    public void onMessage(String payload) {
        if (payload == null) return;
        String[] parts = payload.trim().split("\\s+");
        if (parts.length != 3 || !"CAPITAL_RAISE".equalsIgnoreCase(parts[0])) {
            throw new IllegalArgumentException("Invalid message format. Expected: CAPITAL_RAISE <SYMBOL> <RATIO>");
        }
        String symbol = parts[1];
        BigDecimal ratio = new BigDecimal(parts[2]);
        capitalRaiseService.applyCapitalRaise(symbol, ratio, LocalDateTime.now());
    }
}
