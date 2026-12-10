package com.conceptgroup.wallet.common;

public final class ErrorCodes {

	public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
	public static final String IDEMPOTENCY_KEY_REQUIRED = "IDEMPOTENCY_KEY_REQUIRED";
	public static final String WALLET_NOT_FOUND = "WALLET_NOT_FOUND";
	public static final String USERNAME_TAKEN = "USERNAME_TAKEN";
	public static final String IDEMPOTENCY_KEY_REUSED = "IDEMPOTENCY_KEY_REUSED";
	public static final String INSUFFICIENT_FUNDS = "INSUFFICIENT_FUNDS";
	public static final String SELF_TRANSFER = "SELF_TRANSFER";
	public static final String DAILY_DEBIT_LIMIT_EXCEEDED = "DAILY_DEBIT_LIMIT_EXCEEDED";
	public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

	private ErrorCodes() {
	}

}
