package com.conceptgroup.wallet.wallet;

import java.time.Instant;
import java.util.UUID;

import com.conceptgroup.wallet.money.Money;

public record WalletResponse(
		UUID id,
		String username,
		String fullName,
		String balance,
		String currency,
		Instant createdAt) {

	public static WalletResponse from(Wallet wallet) {
		return new WalletResponse(
				wallet.getId(),
				wallet.getUsername(),
				wallet.getFullName(),
				Money.ofKobo(wallet.getBalanceKobo()).toNairaString(),
				wallet.getCurrency(),
				wallet.getCreatedAt());
	}

}
