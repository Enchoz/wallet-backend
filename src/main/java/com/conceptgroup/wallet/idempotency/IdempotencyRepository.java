package com.conceptgroup.wallet.idempotency;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyRepository extends JpaRepository<IdempotencyRecord, UUID> {

	Optional<IdempotencyRecord> findByWalletIdAndIdempotencyKey(UUID walletId, String idempotencyKey);

}
