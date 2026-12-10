package com.conceptgroup.wallet.ledger;

import java.util.List;
import java.util.UUID;

public interface LedgerService {

	StoredResponse fund(UUID walletId, String idempotencyKey, FundRequest request);

	StoredResponse debit(UUID walletId, String idempotencyKey, DebitRequest request, String path);

	List<TransactionResponse> history(UUID walletId);

}
