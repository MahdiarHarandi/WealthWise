package com.bourse.wealthwise.domain.entity.action.utils;

import com.bourse.wealthwise.domain.entity.action.*;
import java.time.format.DateTimeFormatter;

public class ActionDescriptionVisitor implements ActionVisitor {

    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public String visit(Buy buy) {
        return String.format("[%s] Bought %s of %s @ %d/unit (Total: %s)",
                buy.getDatetime().format(formatter),
                buy.getVolume(),
                buy.getSecurity() != null ? buy.getSecurity().getSymbol() : "UNKNOWN",
                buy.getPrice(),
                buy.getTotalValue());
    }

    @Override
    public String visit(Sale sale) {
        return String.format("[%s] Sold %s of %s @ %d/unit (Total: %s)",
                sale.getDatetime().format(formatter),
                sale.getVolume(),
                sale.getSecurity() != null ? sale.getSecurity().getSymbol() : "UNKNOWN",
                sale.getPrice(),
                sale.getTotalValue());
    }

    @Override
    public String visit(Deposit deposit) {
        return String.format("[%s] Deposited amount: %s",
                deposit.getDatetime().format(formatter),
                deposit.getAmount());
    }

    @Override
    public String visit(Withdrawal withdrawal) {
        return String.format("[%s] Withdrew amount: %s",
                withdrawal.getDatetime().format(formatter),
                withdrawal.getAmount());
    }

    @Override
    public String visit(CapitalRaise capitalRaise) {
        return String.format("[%s] Capital Raise: allocated %s of %s",
                capitalRaise.getDatetime().format(formatter),
                capitalRaise.getVolume(),
                capitalRaise.getSecurity() != null ? capitalRaise.getSecurity().getSymbol() : "UNKNOWN");
    }

    @Override
    public String visit(StockRightUsage stockRightUsage) {
        return String.format("[%s] Used %s of %s -> +%s %s (cost %d/unit)",
                stockRightUsage.getDatetime().format(formatter),
                stockRightUsage.getVolume(),
                stockRightUsage.getRightSecurity() != null ? stockRightUsage.getRightSecurity().getSymbol() : "UNKNOWN",
                stockRightUsage.getVolume(),
                stockRightUsage.getBaseSecurity() != null ? stockRightUsage.getBaseSecurity().getSymbol() : "UNKNOWN",
                stockRightUsage.getCostPerShare());
    }
}
