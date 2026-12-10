package com.conceptgroup.wallet.ledger;

public record StoredResponse(int status, String body) {

	public static StoredResponse created(String body) {
		return new StoredResponse(201, body);
	}

}
