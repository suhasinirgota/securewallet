package com.securewallet.securewallet.wallet.dto;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Setter
public class WalletResponse {
    private Long id;
    private BigDecimal balance;
    private String currency;
    private LocalDateTime createdAt;
}