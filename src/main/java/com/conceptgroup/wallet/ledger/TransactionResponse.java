package com.conceptgroup.wallet.ledger;

import java.time.Instant;
import java.util.UUID;

import com.conceptgroup.wallet.money.Money;

public record TransactionResponse(
		UUID id,
		UUID walletId,
		String type,
		String amount,
		String balanceAfter,
		String description,
		String merchant,
		String cardLast4,
		String idempotencyKey,
		Instant createdAt) {

	public static TransactionResponse from(WalletTransaction transaction) {
		return new TransactionResponse(
				transaction.getId(),
				transaction.getWalletId(),
				transaction.getType().name(),
				Money.ofKobo(transaction.getAmountKobo()).toNairaString(),
				Money.ofKobo(transaction.getBalanceAfterKobo()).toNairaString(),
				transaction.getDescription(),
				transaction.getMerchant(),
				transaction.getCardLast4(),
				transaction.getIdempotencyKey(),
				transaction.getCreatedAt());
	}

}
