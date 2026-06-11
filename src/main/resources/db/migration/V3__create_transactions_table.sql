CREATE TABLE transactions (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    wallet_id       BIGINT NOT NULL,
    type            ENUM('DEPOSIT','WITHDRAWAL','TRANSFER_IN','TRANSFER_OUT') NOT NULL,
    amount          DECIMAL(19, 4) NOT NULL,
    balance_before  DECIMAL(19, 4) NOT NULL,
    balance_after   DECIMAL(19, 4) NOT NULL,
    reference_id    VARCHAR(100) NOT NULL UNIQUE,
    description     VARCHAR(255),
    status          ENUM('SUCCESS', 'FAILED') NOT NULL DEFAULT 'SUCCESS',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_transaction_wallet FOREIGN KEY (wallet_id) REFERENCES wallets(id),
    INDEX idx_wallet_id (wallet_id),
    INDEX idx_created_at (created_at),
    INDEX idx_reference_id (reference_id)
);