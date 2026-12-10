package com.conceptgroup.wallet.ledger;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "wallet_transactions")
public class WalletTransaction {

	@Id
	private UUID id;

	@Column(name = "wallet_id", nullable = false)
	private UUID walletId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TransactionType type;

	@Column(name = "amount_kobo", nullable = false)
	private long amountKobo;

	@Column(name = "balance_after_kobo", nullable = false)
	private long balanceAfterKobo;

	@Column(length = 255)
	private String description;

	@Column(length = 100)
	private String merchant;

	@Column(name = "card_last4", length = 4)
	private String cardLast4;

	@Column(name = "idempotency_key", length = 80)
	private String idempotencyKey;

	@Column(name = "transfer_group_id")
	private UUID transferGroupId;

	@Column(name = "counterparty_wallet_id")
	private UUID counterpartyWalletId;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected WalletTransaction() {
	}

	public static WalletTransaction movement(
			UUID id,
			UUID walletId,
			TransactionType type,
			long amountKobo,
			long balanceAfterKobo,
			String description,
			String merchant,
			String cardLast4,
			String idempotencyKey,
			UUID transferGroupId,
			UUID counterpartyWalletId,
			Instant createdAt) {
		WalletTransaction row = new WalletTransaction();
		row.id = id;
		row.walletId = walletId;
		row.type = type;
		row.amountKobo = amountKobo;
		row.balanceAfterKobo = balanceAfterKobo;
		row.description = description;
		row.merchant = merchant;
		row.cardLast4 = cardLast4;
		row.idempotencyKey = idempotencyKey;
		row.transferGroupId = transferGroupId;
		row.counterpartyWalletId = counterpartyWalletId;
		row.createdAt = createdAt;
		return row;
	}

	public UUID getId() {
		return id;
	}

	public UUID getWalletId() {
		return walletId;
	}

	public TransactionType getType() {
		return type;
	}

	public long getAmountKobo() {
		return amountKobo;
	}

	public long getBalanceAfterKobo() {
		return balanceAfterKobo;
	}

	public String getDescription() {
		return description;
	}

	public String getMerchant() {
		return merchant;
	}

	public String getCardLast4() {
		return cardLast4;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public UUID getTransferGroupId() {
		return transferGroupId;
	}

	public UUID getCounterpartyWalletId() {
		return counterpartyWalletId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
