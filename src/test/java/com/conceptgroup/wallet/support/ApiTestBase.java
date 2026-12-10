package com.conceptgroup.wallet.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.conceptgroup.wallet.PostgresTestConfig;
import com.conceptgroup.wallet.common.ApiError;
import com.conceptgroup.wallet.ledger.TransactionResponse;
import com.conceptgroup.wallet.wallet.CreateWalletRequest;
import com.conceptgroup.wallet.wallet.WalletResponse;

import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Import(PostgresTestConfig.class)
public abstract class ApiTestBase {

	@Autowired
	protected TestRestTemplate http;

	@Autowired
	protected JsonMapper json;

	protected WalletResponse createWallet() {
		String username = "u_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
		ResponseEntity<WalletResponse> response = http.postForEntity(
				"/api/wallets",
				new CreateWalletRequest(username, "Test User"),
				WalletResponse.class);
		assertThat(response.getStatusCode().value()).isEqualTo(201);
		assertThat(response.getBody()).isNotNull();
		return response.getBody();
	}

	protected ResponseEntity<String> fund(UUID walletId, String amount, String idempotencyKey) {
		return postJson("/api/wallets/" + walletId + "/funds", Map.of("amount", amount), idempotencyKey);
	}

	protected ResponseEntity<String> debit(UUID walletId, String amount, String idempotencyKey) {
		Map<String, String> body = new LinkedHashMap<>();
		body.put("amount", amount);
		body.put("merchant", "Shoprite");
		body.put("cardLast4", "4242");
		return postJson("/api/wallets/" + walletId + "/debits", body, idempotencyKey);
	}

	protected ResponseEntity<String> postJson(String path, Object body, String idempotencyKey) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		if (idempotencyKey != null) {
			headers.set("Idempotency-Key", idempotencyKey);
		}
		return http.exchange(path, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
	}

	protected ResponseEntity<TransactionResponse[]> history(UUID walletId) {
		return http.getForEntity("/api/wallets/" + walletId + "/transactions", TransactionResponse[].class);
	}

	protected WalletResponse getWallet(UUID walletId) {
		ResponseEntity<WalletResponse> response = http.getForEntity("/api/wallets/" + walletId, WalletResponse.class);
		assertThat(response.getStatusCode().value()).isEqualTo(200);
		assertThat(response.getBody()).isNotNull();
		return response.getBody();
	}

	protected TransactionResponse readTransaction(ResponseEntity<String> response) {
		assertThat(response.getBody()).isNotNull();
		return json.readValue(response.getBody(), TransactionResponse.class);
	}

	protected ApiError readError(ResponseEntity<String> response) {
		assertThat(response.getBody()).isNotNull();
		return json.readValue(response.getBody(), ApiError.class);
	}

}
