package com.securewallet.securewallet.transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Page<Transaction> findByWalletId(Long walletId, Pageable pageable);

    Page<Transaction> findByWalletIdAndType(Long walletId, TransactionType type, Pageable pageable);

    Optional<Transaction> findByReferenceId(String referenceId);
}
