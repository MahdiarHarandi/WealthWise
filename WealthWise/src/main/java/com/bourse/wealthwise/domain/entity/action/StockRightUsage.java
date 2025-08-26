package com.bourse.wealthwise.domain.entity.action;

import com.bourse.wealthwise.domain.entity.action.utils.ActionVisitor;
import com.bourse.wealthwise.domain.entity.balance.BalanceChange;
import com.bourse.wealthwise.domain.entity.portfolio.Portfolio;
import com.bourse.wealthwise.domain.entity.security.Security;
import com.bourse.wealthwise.domain.entity.security.SecurityChange;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@SuperBuilder
@Getter
public class StockRightUsage extends BaseAction {

    private final Security baseSecurity;
    private final Security rightSecurity;
    private final BigInteger volume;
    private final Integer costPerShare;

    @Override
    public List<SecurityChange> getSecurityChanges() {
        return List.of(
                SecurityChange.builder()
                        .uuid(UUID.randomUUID())
                        .portfolio(this.portfolio)
                        .datetime(this.datetime)
                        .security(this.rightSecurity)
                        .volumeChange(this.volume.negate())
                        .action(this)
                        .build(),
                SecurityChange.builder()
                        .uuid(UUID.randomUUID())
                        .portfolio(this.portfolio)
                        .datetime(this.datetime)
                        .security(this.baseSecurity)
                        .volumeChange(this.volume)
                        .action(this)
                        .build()
        );
    }

    @Override
    public List<BalanceChange> getBalanceChanges() {
        return List.of();
    }

    @Override
    public String accept(ActionVisitor visitor) {
        return visitor.visit(this);
    }
}
