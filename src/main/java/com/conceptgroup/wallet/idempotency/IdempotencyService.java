package com.conceptgroup.wallet.idempotency;

import java.util.UUID;

import com.conceptgroup.wallet.ledger.StoredResponse;

public interface IdempotencyService {

	IdempotencyOutcome begin(UUID walletId, String key, IdempotencyOperation operation, String hash);

	void complete(UUID walletId, String key, IdempotencyOperation operation, String hash, int status, String body);

	StoredResponse loadAfterConflict(UUID walletId, String key, String hash);

}
