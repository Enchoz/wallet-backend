package com.conceptgroup.wallet.money;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.conceptgroup.wallet.common.ApiException;

/**
 * Naira at the API edge, kobo everywhere else. The only type that touches {@link BigDecimal}.
 */
public final class Money {

	public static final long MAX_KOBO = 100_000_000L;

	private final long kobo;

	private Money(long kobo) {
		this.kobo = kobo;
	}

	public static Money parse(BigDecimal naira) {
		if (naira == null) {
			throw ApiException.validation("amount", "Amount is required.");
		}
		BigDecimal scaled;
		try {
			scaled = naira.setScale(2, RoundingMode.UNNECESSARY);
		}
		catch (ArithmeticException ex) {
			throw ApiException.validation("amount", "Amount must have at most 2 decimal places.");
		}
		if (scaled.signum() <= 0) {
			throw ApiException.validation("amount", "Amount must be greater than zero.");
		}
		long kobo;
		try {
			kobo = scaled.movePointRight(2).longValueExact();
		}
		catch (ArithmeticException ex) {
			throw ApiException.validation("amount", "Amount must not exceed 1000000.00.");
		}
		if (kobo > MAX_KOBO) {
			throw ApiException.validation("amount", "Amount must not exceed 1000000.00.");
		}
		return new Money(kobo);
	}

	public static Money ofKobo(long kobo) {
		return new Money(kobo);
	}

	public long kobo() {
		return kobo;
	}

	public String toNairaString() {
		return BigDecimal.valueOf(kobo, 2).toPlainString();
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof Money money && money.kobo == kobo;
	}

	@Override
	public int hashCode() {
		return Long.hashCode(kobo);
	}

	@Override
	public String toString() {
		return toNairaString();
	}

}
