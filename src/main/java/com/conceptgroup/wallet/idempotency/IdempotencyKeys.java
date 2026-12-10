package com.conceptgroup.wallet.idempotency;

import com.conceptgroup.wallet.common.ApiException;
import com.conceptgroup.wallet.common.Text;

public final class IdempotencyKeys {

	public static final String HEADER = "Idempotency-Key";
	public static final int MAX_LENGTH = 80;

	private IdempotencyKeys() {
	}

	public static String require(String raw) {
		String key = Text.trimToNull(raw);
		if (key == null) {
			throw ApiException.idempotencyKeyRequired();
		}
		if (key.length() > MAX_LENGTH) {
			throw ApiException.validation(HEADER, "Idempotency-Key must be at most 80 characters.");
		}
		return key;
	}

}
