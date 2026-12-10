package com.conceptgroup.wallet.common;

import java.util.List;

/**
 * A client-facing failure. The handler turns it into the shared error body.
 * Validation and missing keys are not stored as idempotency results.
 */
public class ApiException extends RuntimeException {

	private final String code;
	private final int status;
	private final List<FieldViolation> fields;

	public ApiException(String code, int status, String message, List<FieldViolation> fields) {
		super(message);
		this.code = code;
		this.status = status;
		this.fields = fields == null ? List.of() : List.copyOf(fields);
	}

	public static ApiException validation(String field, String message) {
		return new ApiException(ErrorCodes.VALIDATION_ERROR, 400, message, List.of(new FieldViolation(field, message)));
	}

	public static ApiException notFound(String message) {
		return new ApiException(ErrorCodes.WALLET_NOT_FOUND, 404, message, List.of());
	}

	public static ApiException conflict(String code, String message) {
		return new ApiException(code, 409, message, List.of());
	}

	public static ApiException unprocessable(String code, String message) {
		return new ApiException(code, 422, message, List.of());
	}

	public static ApiException idempotencyKeyRequired() {
		return new ApiException(ErrorCodes.IDEMPOTENCY_KEY_REQUIRED, 400, "Idempotency-Key header is required.", List.of());
	}

	public String code() {
		return code;
	}

	public int status() {
		return status;
	}

	public List<FieldViolation> fields() {
		return fields;
	}

	public record FieldViolation(String field, String message) {
	}

}
