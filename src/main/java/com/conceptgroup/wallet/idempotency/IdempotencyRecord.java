package com.conceptgroup.wallet.idempotency;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "idempotency_records")
public class IdempotencyRecord {

	@Id
	private UUID id;

	@Column(name = "wallet_id", nullable = false)
	private UUID walletId;

	@Column(name = "idempotency_key", nullable = false, length = 80)
	private String idempotencyKey;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private IdempotencyOperation operation;

	@Column(name = "request_hash", nullable = false, length = 64)
	private String requestHash;

	@Column(name = "response_status", nullable = false)
	private int responseStatus;

	@Column(name = "response_body", nullable = false, columnDefinition = "text")
	private String responseBody;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected IdempotencyRecord() {
	}

	public static IdempotencyRecord captured(
			UUID id,
			UUID walletId,
			String idempotencyKey,
			IdempotencyOperation operation,
			String requestHash,
			int responseStatus,
			String responseBody,
			Instant createdAt) {
		IdempotencyRecord row = new IdempotencyRecord();
		row.id = id;
		row.walletId = walletId;
		row.idempotencyKey = idempotencyKey;
		row.operation = operation;
		row.requestHash = requestHash;
		row.responseStatus = responseStatus;
		row.responseBody = responseBody;
		row.createdAt = createdAt;
		return row;
	}

	public UUID getId() {
		return id;
	}

	public UUID getWalletId() {
		return walletId;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public IdempotencyOperation getOperation() {
		return operation;
	}

	public String getRequestHash() {
		return requestHash;
	}

	public int getResponseStatus() {
		return responseStatus;
	}

	public String getResponseBody() {
		return responseBody;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
