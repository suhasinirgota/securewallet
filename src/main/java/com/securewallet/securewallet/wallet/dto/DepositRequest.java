package com.securewallet.securewallet.wallet.dto;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter @Setter
public class DepositRequest {

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "1.00", message = "Minimum deposit is 1.00")
    @DecimalMax(value = "100000.00", message = "Maximum deposit per transaction is 100,000")
    private BigDecimal amount;

    private String description;
}