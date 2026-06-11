package com.securewallet.securewallet.wallet;
import com.securewallet.securewallet.transaction.*;
import com.securewallet.securewallet.transaction.dto.*;
import com.securewallet.securewallet.wallet.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @GetMapping("/balance")
    public ResponseEntity<WalletResponse> getBalance(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(walletService.getBalance(userDetails.getUsername()));
    }

    @PostMapping("/deposit")
    public ResponseEntity<WalletResponse> deposit(
        @AuthenticationPrincipal UserDetails userDetails,
        @Valid @RequestBody DepositRequest request
    ) {
        return ResponseEntity.ok(walletService.deposit(userDetails.getUsername(), request));
    }

    @PostMapping("/withdraw")
    public ResponseEntity<WalletResponse> withdraw(
        @AuthenticationPrincipal UserDetails userDetails,
        @Valid @RequestBody WithdrawRequest request
    ) {
        return ResponseEntity.ok(walletService.withdraw(userDetails.getUsername(), request));
    }
}