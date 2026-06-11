package com.securewallet.securewallet.transaction;
import com.securewallet.securewallet.transaction.dto.*;
import com.securewallet.securewallet.user.*;
import com.securewallet.securewallet.wallet.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class TransactionController {

    private final WalletService walletService;
    private final TransactionRepository transactionRepository;
    private final WalletRepository walletRepository;
    private final UserRepository userRepository;

    @PostMapping("/api/transfers")
    public ResponseEntity<Void> transfer(
        @AuthenticationPrincipal UserDetails userDetails,
        @Valid @RequestBody TransferRequest request
    ) {
        walletService.transfer(userDetails.getUsername(), request);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/api/transactions")
    public ResponseEntity<Page<TransactionResponse>> getTransactions(
        @AuthenticationPrincipal UserDetails userDetails,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(required = false) TransactionType type
    ) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        Wallet wallet = walletRepository.findByUserId(user.getId()).orElseThrow();

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());

        Page<Transaction> transactions = type != null
            ? transactionRepository.findByWalletIdAndType(wallet.getId(), type, pageable)
            : transactionRepository.findByWalletId(wallet.getId(), pageable);

        Page<TransactionResponse> response = transactions.map(this::mapToResponse);
        return ResponseEntity.ok(response);
    }

    private TransactionResponse mapToResponse(Transaction tx) {
        TransactionResponse response = new TransactionResponse();
        response.setId(tx.getId());
        response.setType(tx.getType().name());
        response.setAmount(tx.getAmount());
        response.setBalanceBefore(tx.getBalanceBefore());
        response.setBalanceAfter(tx.getBalanceAfter());
        response.setReferenceId(tx.getReferenceId());
        response.setDescription(tx.getDescription());
        response.setStatus(tx.getStatus().name());
        response.setCreatedAt(tx.getCreatedAt());
        return response;
    }
}
