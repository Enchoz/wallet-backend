package com.conceptgroup.wallet.wallet;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "wallets")
public class Wallet {

	@Id
	private UUID id;

	@Column(nullable = false, unique = true, length = 30)
	private String username;

	@Column(name = "full_name", nullable = false, length = 100)
	private String fullName;

	@Column(name = "balance_kobo", nullable = false)
	private long balanceKobo;

	@Column(nullable = false, length = 3)
	private String currency;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected Wallet() {
	}

	public static Wallet open(UUID id, String username, String fullName, Instant createdAt) {
		Wallet wallet = new Wallet();
		wallet.id = id;
		wallet.username = username;
		wallet.fullName = fullName;
		wallet.balanceKobo = 0L;
		wallet.currency = "NGN";
		wallet.createdAt = createdAt;
		return wallet;
	}

	public void credit(long kobo) {
		if (kobo <= 0) {
			throw new IllegalArgumentException("Credit amount must be positive.");
		}
		this.balanceKobo += kobo;
	}

	public void debit(long kobo) {
		if (kobo <= 0) {
			throw new IllegalArgumentException("Debit amount must be positive.");
		}
		if (this.balanceKobo < kobo) {
			throw new IllegalStateException("Insufficient funds.");
		}
		this.balanceKobo -= kobo;
	}

	public UUID getId() {
		return id;
	}

	public String getUsername() {
		return username;
	}

	public String getFullName() {
		return fullName;
	}

	public long getBalanceKobo() {
		return balanceKobo;
	}

	public String getCurrency() {
		return currency;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
