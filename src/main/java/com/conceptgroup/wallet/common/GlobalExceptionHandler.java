package com.conceptgroup.wallet.common;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private final Clock clock;

	public GlobalExceptionHandler(Clock clock) {
		this.clock = clock;
	}

	@ExceptionHandler(ApiException.class)
	public ResponseEntity<ApiError> handleApi(ApiException ex, HttpServletRequest request) {
		return respond(ApiError.from(ex, request.getRequestURI(), now()));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
		List<ApiError.FieldError> fields = ex.getBindingResult().getFieldErrors().stream()
				.map(error -> new ApiError.FieldError(error.getField(),
						error.getDefaultMessage() == null ? "Invalid value." : error.getDefaultMessage()))
				.toList();
		String message = fields.isEmpty() ? "Request is invalid." : fields.get(0).message();
		return respond(ApiError.of(ErrorCodes.VALIDATION_ERROR, message, 400, request.getRequestURI(), now(), fields));
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiError> handleConstraint(ConstraintViolationException ex, HttpServletRequest request) {
		List<ApiError.FieldError> fields = ex.getConstraintViolations().stream()
				.map(v -> new ApiError.FieldError(v.getPropertyPath().toString(), v.getMessage()))
				.toList();
		String message = fields.isEmpty() ? "Request is invalid." : fields.get(0).message();
		return respond(ApiError.of(ErrorCodes.VALIDATION_ERROR, message, 400, request.getRequestURI(), now(), fields));
	}

	@ExceptionHandler(MissingRequestHeaderException.class)
	public ResponseEntity<ApiError> handleMissingHeader(MissingRequestHeaderException ex, HttpServletRequest request) {
		if ("Idempotency-Key".equalsIgnoreCase(ex.getHeaderName())) {
			return respond(ApiError.from(ApiException.idempotencyKeyRequired(), request.getRequestURI(), now()));
		}
		return respond(ApiError.of(ErrorCodes.VALIDATION_ERROR, ex.getMessage(), 400, request.getRequestURI(), now(),
				List.of()));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiError> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
		return respond(ApiError.of(ErrorCodes.VALIDATION_ERROR, "Request body is invalid JSON.", 400,
				request.getRequestURI(), now(), List.of()));
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
			HttpServletRequest request) {
		if (ex.getRequiredType() != null && UUID.class.equals(ex.getRequiredType())) {
			return respond(ApiError.from(ApiException.notFound("Wallet not found."), request.getRequestURI(), now()));
		}
		String field = ex.getName();
		return respond(ApiError.of(ErrorCodes.VALIDATION_ERROR, "Invalid value for " + field + ".", 400,
				request.getRequestURI(), now(), List.of(new ApiError.FieldError(field, "Invalid value."))));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiError> handleUnknown(Exception ex, HttpServletRequest request) {
		log.error("Unhandled error on {}", request.getRequestURI(), ex);
		return respond(ApiError.of(ErrorCodes.INTERNAL_ERROR, "An unexpected error occurred.", 500,
				request.getRequestURI(), now(), List.of()));
	}

	private Instant now() {
		return clock.instant();
	}

	private static ResponseEntity<ApiError> respond(ApiError body) {
		return ResponseEntity.status(body.status()).body(body);
	}

}
