package com.conceptgroup.wallet.idempotency;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

@Component
public class RequestHash {

	private final JsonMapper jsonMapper;

	public RequestHash(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	public String fund(long amountKobo, String description) {
		Map<String, Object> payload = new TreeMap<>();
		payload.put("amountKobo", amountKobo);
		payload.put("description", description == null ? "" : description);
		payload.put("operation", IdempotencyOperation.FUND.name());
		return sha256(write(payload));
	}

	public String debit(long amountKobo, String description, String merchant, String cardLast4) {
		Map<String, Object> payload = new TreeMap<>();
		payload.put("amountKobo", amountKobo);
		payload.put("cardLast4", cardLast4);
		payload.put("description", description == null ? "" : description);
		payload.put("merchant", merchant);
		payload.put("operation", IdempotencyOperation.DEBIT.name());
		return sha256(write(payload));
	}

	public String transfer(long amountKobo, String description, String destinationUsername) {
		Map<String, Object> payload = new TreeMap<>();
		payload.put("amountKobo", amountKobo);
		payload.put("description", description == null ? "" : description);
		payload.put("destinationUsername", destinationUsername);
		payload.put("operation", IdempotencyOperation.TRANSFER.name());
		return sha256(write(payload));
	}

	private String write(Map<String, Object> payload) {
		return jsonMapper.writeValueAsString(payload);
	}

	static String sha256(String canonicalJson) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(canonicalJson.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 is required", ex);
		}
	}

}
