package com.conceptgroup.wallet.ledger;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<WalletTransaction, UUID> {

	List<WalletTransaction> findByWalletIdOrderByCreatedAtDescIdDesc(UUID walletId);

}
