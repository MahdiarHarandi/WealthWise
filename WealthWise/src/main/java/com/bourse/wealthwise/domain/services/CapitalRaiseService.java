package com.bourse.wealthwise.domain.services;

import com.bourse.wealthwise.domain.entity.action.ActionType;
import com.bourse.wealthwise.domain.entity.action.Actor;
import com.bourse.wealthwise.domain.entity.action.BaseAction;
import com.bourse.wealthwise.domain.entity.action.CapitalRaise;
import com.bourse.wealthwise.domain.entity.portfolio.Portfolio;
import com.bourse.wealthwise.domain.entity.security.Security;
import com.bourse.wealthwise.domain.entity.security.SecurityChange;
import com.bourse.wealthwise.repository.ActionRepository;
import com.bourse.wealthwise.repository.PortfolioRepository;
import com.bourse.wealthwise.repository.SecurityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CapitalRaiseService {

    private final ActionRepository actionRepository;
    private final PortfolioRepository portfolioRepository;
    private final SecurityRepository securityRepository;

    /**
     * اعمال افزایش سرمایه برای همه پورتفوها
     *
     * @param baseSymbol نماد سهم اصلی (مثلاً "Foolad")
     * @param ratio      نسبت حق‌تقدم به هر سهم (مثلاً 0.5)
     * @param when       زمان ثبت اکشن
     */
    public void applyCapitalRaise(String baseSymbol, BigDecimal ratio, LocalDateTime when) {
        if (ratio == null || ratio.compareTo(BigDecimal.ZERO) <= 0) return;

        // سهم پایه را پیدا کن
        Security base = securityRepository.findSecurityBySymbol(baseSymbol);
        if (base == null) {
            throw new IllegalArgumentException("Base security not found by symbol: " + baseSymbol);
        }

        // نماد حق‌تقدم را با فرض "H" + symbol پیدا کن (باید قبلاً در ریپو ثبت شده باشد)
        String rightSymbol = "H" + baseSymbol;
        Security right = securityRepository.findSecurityBySymbol(rightSymbol);
        if (right == null) {
            throw new IllegalArgumentException("Right security not found by symbol: " + rightSymbol);
        }

        for (Portfolio p : portfolioRepository.findAll()) {
            BigInteger baseVolume = getVolumeForSymbolUpTo(p.getUuid(), baseSymbol, when);
            if (baseVolume.signum() <= 0) {
                continue;
            }

            BigInteger rightsQty = ratio
                    .multiply(new BigDecimal(baseVolume))
                    .setScale(0, RoundingMode.FLOOR)
                    .toBigInteger();

            if (rightsQty.signum() <= 0) continue;

            CapitalRaise cr = CapitalRaise.builder()
                    .uuid(UUID.randomUUID().toString())
                    .portfolio(p)
                    .datetime(when)
                    .security(right)
                    .volume(rightsQty)
                    .actor(Actor.PUBLISHER)
                    .actionType(ActionType.CAPITAL_RAISE)
                    .build();

            actionRepository.save(cr);
        }
    }

    private BigInteger getVolumeForSymbolUpTo(String portfolioId, String symbol, LocalDateTime upTo) {
        List<BaseAction> actions = actionRepository.findAllActionsOf(portfolioId);
        BigInteger total = BigInteger.ZERO;
        for (BaseAction a : actions) {
            if (a.getDatetime() == null || a.getDatetime().isAfter(upTo)) continue;
            for (SecurityChange sc : a.getSecurityChanges()) {
                if (sc.getSecurity() != null && symbol.equals(sc.getSecurity().getSymbol())) {
                    total = total.add(sc.getVolumeChange());
                }
            }
        }
        return total;
    }
}
