package com.conceptgroup.wallet.ledger;

import java.util.UUID;

public interface LedgerService {

	StoredResponse fund(UUID walletId, String idempotencyKey, FundRequest request);

}
