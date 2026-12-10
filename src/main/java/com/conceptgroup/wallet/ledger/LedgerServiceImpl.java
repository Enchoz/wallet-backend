package com.conceptgroup.wallet.ledger;

import java.time.Clock;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.conceptgroup.wallet.common.ApiException;
import com.conceptgroup.wallet.common.Text;
import com.conceptgroup.wallet.idempotency.IdempotencyKeys;
import com.conceptgroup.wallet.idempotency.IdempotencyOperation;
import com.conceptgroup.wallet.idempotency.IdempotencyOutcome;
import com.conceptgroup.wallet.idempotency.IdempotencyService;
import com.conceptgroup.wallet.idempotency.RequestHash;
import com.conceptgroup.wallet.money.Money;
import com.conceptgroup.wallet.wallet.Wallet;
import com.conceptgroup.wallet.wallet.WalletRepository;

import tools.jackson.databind.json.JsonMapper;

@Service
public class LedgerServiceImpl implements LedgerService {

	private final WalletRepository wallets;
	private final TransactionRepository transactions;
	private final IdempotencyService idempotency;
	private final RequestHash requestHash;
	private final JsonMapper jsonMapper;
	private final Clock clock;
	private final TransactionTemplate transactionTemplate;

	public LedgerServiceImpl(
			WalletRepository wallets,
			TransactionRepository transactions,
			IdempotencyService idempotency,
			RequestHash requestHash,
			JsonMapper jsonMapper,
			Clock clock,
			PlatformTransactionManager transactionManager) {
		this.wallets = wallets;
		this.transactions = transactions;
		this.idempotency = idempotency;
		this.requestHash = requestHash;
		this.jsonMapper = jsonMapper;
		this.clock = clock;
		this.transactionTemplate = new TransactionTemplate(transactionManager);
	}

	@Override
	public StoredResponse fund(UUID walletId, String idempotencyKey, FundRequest request) {
		String key = IdempotencyKeys.require(idempotencyKey);
		Money amount = Money.parse(request.amount());
		String description = Text.trimToNull(request.description());
		String hash = requestHash.fund(amount.kobo(), description);
		try {
			return transactionTemplate.execute(status -> applyFund(walletId, key, amount, description, hash));
		}
		catch (DataIntegrityViolationException ex) {
			return idempotency.loadAfterConflict(walletId, key, hash);
		}
	}

	private StoredResponse applyFund(UUID walletId, String key, Money amount, String description, String hash) {
		Wallet wallet = requireWalletForUpdate(walletId);
		IdempotencyOutcome outcome = idempotency.begin(wallet.getId(), key, IdempotencyOperation.FUND, hash);
		if (outcome instanceof IdempotencyOutcome.Replay replay) {
			return replay.response();
		}
		wallet.credit(amount.kobo());
		WalletTransaction row = WalletTransaction.movement(
				UUID.randomUUID(),
				wallet.getId(),
				TransactionType.FUND,
				amount.kobo(),
				wallet.getBalanceKobo(),
				description,
				null,
				null,
				key,
				null,
				null,
				clock.instant());
		transactions.save(row);
		wallets.save(wallet);
		String body = writeJson(TransactionResponse.from(row));
		idempotency.complete(wallet.getId(), key, IdempotencyOperation.FUND, hash, 201, body);
		return StoredResponse.created(body);
	}

	private Wallet requireWalletForUpdate(UUID walletId) {
		return wallets.findByIdForUpdate(walletId)
				.orElseThrow(() -> ApiException.notFound("Wallet not found."));
	}

	private String writeJson(Object body) {
		return jsonMapper.writeValueAsString(body);
	}

}
