package com.conceptgroup.wallet.ledger;

import java.time.Clock;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.conceptgroup.wallet.common.ApiException;
import com.conceptgroup.wallet.common.Text;
import com.conceptgroup.wallet.idempotency.IdempotencyKeys;
import com.conceptgroup.wallet.money.Money;
import com.conceptgroup.wallet.wallet.Wallet;
import com.conceptgroup.wallet.wallet.WalletRepository;

import tools.jackson.databind.json.JsonMapper;

@Service
public class LedgerServiceImpl implements LedgerService {

	private final WalletRepository wallets;
	private final TransactionRepository transactions;
	private final JsonMapper jsonMapper;
	private final Clock clock;

	public LedgerServiceImpl(
			WalletRepository wallets,
			TransactionRepository transactions,
			JsonMapper jsonMapper,
			Clock clock) {
		this.wallets = wallets;
		this.transactions = transactions;
		this.jsonMapper = jsonMapper;
		this.clock = clock;
	}

	@Override
	@Transactional
	public StoredResponse fund(UUID walletId, String idempotencyKey, FundRequest request) {
		String key = IdempotencyKeys.require(idempotencyKey);
		Money amount = Money.parse(request.amount());
		String description = Text.trimToNull(request.description());
		Wallet wallet = wallets.findByIdForUpdate(walletId)
				.orElseThrow(() -> ApiException.notFound("Wallet not found."));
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
		return StoredResponse.created(writeJson(TransactionResponse.from(row)));
	}

	private String writeJson(Object body) {
		return jsonMapper.writeValueAsString(body);
	}

}
