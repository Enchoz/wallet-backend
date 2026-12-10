package com.conceptgroup.wallet.idempotency;

import java.time.Clock;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.conceptgroup.wallet.common.ApiException;
import com.conceptgroup.wallet.common.ErrorCodes;
import com.conceptgroup.wallet.ledger.StoredResponse;

@Service
public class IdempotencyServiceImpl implements IdempotencyService {

	private final IdempotencyRepository records;
	private final Clock clock;

	public IdempotencyServiceImpl(IdempotencyRepository records, Clock clock) {
		this.records = records;
		this.clock = clock;
	}

	@Override
	public IdempotencyOutcome begin(UUID walletId, String key, IdempotencyOperation operation, String hash) {
		return records.findByWalletIdAndIdempotencyKey(walletId, key)
				.map(existing -> replayOrConflict(existing, hash))
				.orElseGet(IdempotencyOutcome.Proceed::new);
	}

	@Override
	public void complete(UUID walletId, String key, IdempotencyOperation operation, String hash, int status,
			String body) {
		records.saveAndFlush(IdempotencyRecord.captured(
				UUID.randomUUID(),
				walletId,
				key,
				operation,
				hash,
				status,
				body,
				clock.instant()));
	}

	@Override
	@Transactional(readOnly = true)
	public StoredResponse loadAfterConflict(UUID walletId, String key, String hash) {
		IdempotencyRecord existing = records.findByWalletIdAndIdempotencyKey(walletId, key)
				.orElseThrow(() -> ApiException.conflict(ErrorCodes.IDEMPOTENCY_KEY_REUSED,
						"Idempotency-Key was already used with a different request."));
		if (!(replayOrConflict(existing, hash) instanceof IdempotencyOutcome.Replay replay)) {
			throw ApiException.conflict(ErrorCodes.IDEMPOTENCY_KEY_REUSED,
					"Idempotency-Key was already used with a different request.");
		}
		return replay.response();
	}

	private static IdempotencyOutcome replayOrConflict(IdempotencyRecord existing, String hash) {
		if (!existing.getRequestHash().equals(hash)) {
			throw ApiException.conflict(ErrorCodes.IDEMPOTENCY_KEY_REUSED,
					"Idempotency-Key was already used with a different request.");
		}
		return new IdempotencyOutcome.Replay(
				new StoredResponse(existing.getResponseStatus(), existing.getResponseBody()));
	}

}
