package com.bourse.wealthwise.domain.services.dto;

import com.bourse.wealthwise.domain.entity.security.Security;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

import java.math.BigInteger;

@Getter
@AllArgsConstructor
@ToString
public class PortfolioHoldingView {
    private final Security security;
    private final BigInteger volume;
    private final BigInteger value;
}
