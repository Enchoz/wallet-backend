package com.conceptgroup.wallet.ledger;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.conceptgroup.wallet.common.ApiError;
import com.conceptgroup.wallet.common.ApiException;
import com.conceptgroup.wallet.common.ErrorCodes;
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

	private static final Pattern CARD_LAST4 = Pattern.compile("^[0-9]{4}$");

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

	@Override
	public StoredResponse debit(UUID walletId, String idempotencyKey, DebitRequest request, String path) {
		String key = IdempotencyKeys.require(idempotencyKey);
		Money amount = Money.parse(request.amount());
		String merchant = requireMerchant(request.merchant());
		String cardLast4 = requireCardLast4(request.cardLast4());
		String description = Text.trimToNull(request.description());
		String hash = requestHash.debit(amount.kobo(), description, merchant, cardLast4);
		try {
			return transactionTemplate.execute(
					status -> applyDebit(walletId, key, amount, merchant, cardLast4, description, hash, path));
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

	private StoredResponse applyDebit(
			UUID walletId,
			String key,
			Money amount,
			String merchant,
			String cardLast4,
			String description,
			String hash,
			String path) {
		Wallet wallet = requireWalletForUpdate(walletId);
		IdempotencyOutcome outcome = idempotency.begin(wallet.getId(), key, IdempotencyOperation.DEBIT, hash);
		if (outcome instanceof IdempotencyOutcome.Replay replay) {
			return replay.response();
		}
		if (wallet.getBalanceKobo() < amount.kobo()) {
			return storeBusinessError(wallet.getId(), key, IdempotencyOperation.DEBIT, hash, path,
					ErrorCodes.INSUFFICIENT_FUNDS, "Wallet balance is not enough for this debit.");
		}
		wallet.debit(amount.kobo());
		WalletTransaction row = WalletTransaction.movement(
				UUID.randomUUID(),
				wallet.getId(),
				TransactionType.DEBIT,
				amount.kobo(),
				wallet.getBalanceKobo(),
				description,
				merchant,
				cardLast4,
				key,
				null,
				null,
				clock.instant());
		transactions.save(row);
		wallets.save(wallet);
		String body = writeJson(TransactionResponse.from(row));
		idempotency.complete(wallet.getId(), key, IdempotencyOperation.DEBIT, hash, 201, body);
		return StoredResponse.created(body);
	}

	private StoredResponse storeBusinessError(
			UUID walletId,
			String key,
			IdempotencyOperation operation,
			String hash,
			String path,
			String code,
			String message) {
		ApiError error = ApiError.of(code, message, 422, path, clock.instant(), List.of());
		String body = writeJson(error);
		idempotency.complete(walletId, key, operation, hash, 422, body);
		return new StoredResponse(422, body);
	}

	private static String requireMerchant(String raw) {
		String merchant = Text.trimToNull(raw);
		if (merchant == null || merchant.length() > 100) {
			throw ApiException.validation("merchant", "Merchant is required and must be at most 100 characters.");
		}
		return merchant;
	}

	private static String requireCardLast4(String raw) {
		String cardLast4 = Text.trimToNull(raw);
		if (cardLast4 == null || !CARD_LAST4.matcher(cardLast4).matches()) {
			throw ApiException.validation("cardLast4", "Card last 4 must be exactly four digits.");
		}
		return cardLast4;
	}

	@Override
	@Transactional(readOnly = true)
	public List<TransactionResponse> history(UUID walletId) {
		if (!wallets.existsById(walletId)) {
			throw ApiException.notFound("Wallet not found.");
		}
		return transactions.findByWalletIdOrderByCreatedAtDescIdDesc(walletId).stream()
				.map(TransactionResponse::from)
				.toList();
	}

	private Wallet requireWalletForUpdate(UUID walletId) {
		return wallets.findByIdForUpdate(walletId)
				.orElseThrow(() -> ApiException.notFound("Wallet not found."));
	}

	private String writeJson(Object body) {
		return jsonMapper.writeValueAsString(body);
	}

}
