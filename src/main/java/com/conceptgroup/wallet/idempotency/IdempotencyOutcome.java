package com.conceptgroup.wallet.idempotency;

import com.conceptgroup.wallet.ledger.StoredResponse;

public sealed interface IdempotencyOutcome {

	record Proceed() implements IdempotencyOutcome {
	}

	record Replay(StoredResponse response) implements IdempotencyOutcome {
	}

}
