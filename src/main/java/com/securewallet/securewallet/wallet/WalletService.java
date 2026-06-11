package com.securewallet.securewallet.wallet;
import com.securewallet.securewallet.exception.*;
import com.securewallet.securewallet.transaction.*;
import com.securewallet.securewallet.transaction.dto.TransferRequest;
import com.securewallet.securewallet.user.*;
import com.securewallet.securewallet.wallet.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletService {

    private final WalletRepository walletRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    // Cache balance — evicted on deposit/withdraw/transfer
    @Cacheable(value = "walletBalance", key = "#email")
    public WalletResponse getBalance(String email) {
        Wallet wallet = getWalletByEmail(email);
        log.debug("Fetching balance from DB for: {}", email);
        return mapToResponse(wallet);
    }

    @Transactional
    @CacheEvict(value = "walletBalance", key = "#email")
    public WalletResponse deposit(String email, DepositRequest request) {
        // Lock wallet row — prevents concurrent modification
        Wallet wallet = walletRepository.findByUserIdWithLock(
            getUserByEmail(email).getId()
        ).orElseThrow(() -> new WalletNotFoundException("Wallet not found"));

        BigDecimal before = wallet.getBalance();
        BigDecimal after = before.add(request.getAmount());
        wallet.setBalance(after);
        walletRepository.save(wallet);

        // Record transaction
        recordTransaction(wallet, TransactionType.DEPOSIT, request.getAmount(),
                          before, after, request.getDescription());

        log.info("Deposit: {} → {} for {}", request.getAmount(), after, email);
        return mapToResponse(wallet);
    }

    @Transactional
    @CacheEvict(value = "walletBalance", key = "#email")
    public WalletResponse withdraw(String email, WithdrawRequest request) {
        Wallet wallet = walletRepository.findByUserIdWithLock(
            getUserByEmail(email).getId()
        ).orElseThrow(() -> new WalletNotFoundException("Wallet not found"));

        if (wallet.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientFundsException(
                "Insufficient funds. Available: " + wallet.getBalance()
            );
        }

        BigDecimal before = wallet.getBalance();
        BigDecimal after = before.subtract(request.getAmount());
        wallet.setBalance(after);
        walletRepository.save(wallet);

        recordTransaction(wallet, TransactionType.WITHDRAWAL, request.getAmount(),
                          before, after, request.getDescription());

        log.info("Withdrawal: {} → {} for {}", request.getAmount(), after, email);
        return mapToResponse(wallet);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "walletBalance", key = "#senderEmail"),
        @CacheEvict(value = "walletBalance", key = "#request.recipientEmail")
    })
    public void transfer(String senderEmail, TransferRequest request) {
        if (senderEmail.equalsIgnoreCase(request.getRecipientEmail())) {
            throw new IllegalArgumentException("Cannot transfer to yourself");
        }

        User sender = getUserByEmail(senderEmail);
        User recipient = getUserByEmail(request.getRecipientEmail());

        // Always lock in consistent order — lower ID first
        // Prevents deadlock when A→B and B→A happen simultaneously
        Long firstId = Math.min(sender.getId(), recipient.getId());
        Long secondId = Math.max(sender.getId(), recipient.getId());

        Wallet firstWallet = walletRepository.findByUserIdWithLock(firstId)
            .orElseThrow(() -> new WalletNotFoundException("Wallet not found"));
        Wallet secondWallet = walletRepository.findByUserIdWithLock(secondId)
            .orElseThrow(() -> new WalletNotFoundException("Wallet not found"));

        Wallet senderWallet = sender.getId().equals(firstId) ? firstWallet : secondWallet;
        Wallet recipientWallet = recipient.getId().equals(firstId) ? firstWallet : secondWallet;

        if (senderWallet.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientFundsException(
                "Insufficient funds. Available: " + senderWallet.getBalance()
            );
        }

        BigDecimal senderBefore = senderWallet.getBalance();
        BigDecimal senderAfter = senderBefore.subtract(request.getAmount());
        senderWallet.setBalance(senderAfter);

        BigDecimal recipientBefore = recipientWallet.getBalance();
        BigDecimal recipientAfter = recipientBefore.add(request.getAmount());
        recipientWallet.setBalance(recipientAfter);

        walletRepository.save(senderWallet);
        walletRepository.save(recipientWallet);

        String sharedRef = UUID.randomUUID().toString();
        String desc = request.getDescription() != null ? request.getDescription()
            : "Transfer to " + request.getRecipientEmail();

        recordTransactionWithRef(senderWallet, TransactionType.TRANSFER_OUT,
            request.getAmount(), senderBefore, senderAfter, desc + " | OUT", sharedRef + "-OUT");
        recordTransactionWithRef(recipientWallet, TransactionType.TRANSFER_IN,
            request.getAmount(), recipientBefore, recipientAfter, desc + " | IN", sharedRef + "-IN");

        log.info("Transfer: {} from {} to {}", request.getAmount(), senderEmail,
                 request.getRecipientEmail());
    }

    private void recordTransaction(Wallet wallet, TransactionType type, BigDecimal amount,
                                   BigDecimal before, BigDecimal after, String description) {
        recordTransactionWithRef(wallet, type, amount, before, after, description,
                                 UUID.randomUUID().toString());
    }

    private void recordTransactionWithRef(Wallet wallet, TransactionType type, BigDecimal amount,
                                          BigDecimal before, BigDecimal after,
                                          String description, String referenceId) {
        Transaction tx = Transaction.builder()
            .wallet(wallet)
            .type(type)
            .amount(amount)
            .balanceBefore(before)
            .balanceAfter(after)
            .referenceId(referenceId)
            .description(description)
            .status(TransactionStatus.SUCCESS)
            .build();
        transactionRepository.save(tx);
    }

    private WalletResponse mapToResponse(Wallet wallet) {
        WalletResponse response = new WalletResponse();
        response.setId(wallet.getId());
        response.setBalance(wallet.getBalance());
        response.setCurrency(wallet.getCurrency());
        response.setCreatedAt(wallet.getCreatedAt());
        return response;
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
            .orElseThrow(() -> new UserNotFoundException("User not found: " + email));
    }

    private Wallet getWalletByEmail(String email) {
        User user = getUserByEmail(email);
        return walletRepository.findByUserId(user.getId())
            .orElseThrow(() -> new WalletNotFoundException("Wallet not found for: " + email));
    }
}