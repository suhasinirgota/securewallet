package com.securewallet.securewallet.transaction.dto;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter @Setter
public class TransferRequest {

    @NotBlank(message = "Recipient email is required")
    @Email(message = "Must be a valid email")
    private String recipientEmail;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "1.00", message = "Minimum transfer is 1.00")
    private BigDecimal amount;

    private String description;
}