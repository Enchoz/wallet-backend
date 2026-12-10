package com.conceptgroup.wallet.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import com.conceptgroup.wallet.common.ApiError;
import com.conceptgroup.wallet.common.ErrorCodes;
import com.conceptgroup.wallet.support.ApiTestBase;

class WalletApiTest extends ApiTestBase {

	@Test
	void createListAndFetchWallets() {
		WalletResponse first = createWallet();
		assertThat(first.balance()).isEqualTo("0.00");
		assertThat(first.currency()).isEqualTo("NGN");
		assertThat(first.fullName()).isEqualTo("Test User");

		WalletResponse second = createWallet();

		ResponseEntity<WalletResponse[]> list = http.getForEntity("/api/wallets", WalletResponse[].class);
		assertThat(list.getStatusCode().value()).isEqualTo(200);
		assertThat(list.getBody()).isNotNull();
		assertThat(list.getBody()[0].id()).isEqualTo(second.id());

		ResponseEntity<WalletResponse> byId = http.getForEntity("/api/wallets/" + first.id(), WalletResponse.class);
		assertThat(byId.getStatusCode().value()).isEqualTo(200);
		assertThat(byId.getBody()).isNotNull();
		assertThat(byId.getBody().username()).isEqualTo(first.username());

		ResponseEntity<WalletResponse> byUsername = http.getForEntity(
				"/api/wallets/by-username/" + first.username(),
				WalletResponse.class);
		assertThat(byUsername.getStatusCode().value()).isEqualTo(200);
		assertThat(byUsername.getBody()).isNotNull();
		assertThat(byUsername.getBody().id()).isEqualTo(first.id());
	}

	@Test
	void duplicateUsernameIsConflict() {
		WalletResponse created = createWallet();
		ResponseEntity<ApiError> duplicate = http.postForEntity(
				"/api/wallets",
				new CreateWalletRequest(created.username(), "Someone Else"),
				ApiError.class);
		assertThat(duplicate.getStatusCode().value()).isEqualTo(409);
		assertThat(duplicate.getBody()).isNotNull();
		assertThat(duplicate.getBody().code()).isEqualTo(ErrorCodes.USERNAME_TAKEN);
		assertThat(duplicate.getBody().fields()).isEmpty();
	}

	@Test
	void invalidUsernameIsValidationError() {
		ResponseEntity<ApiError> response = http.postForEntity(
				"/api/wallets",
				new CreateWalletRequest("ab", "Ada"),
				ApiError.class);
		assertThat(response.getStatusCode().value()).isEqualTo(400);
		assertThat(response.getBody()).isNotNull();
		assertThat(response.getBody().code()).isEqualTo(ErrorCodes.VALIDATION_ERROR);
		assertThat(response.getBody().fields()).isNotEmpty();
	}

	@Test
	void unknownWalletIsNotFound() {
		ResponseEntity<ApiError> missing = http.getForEntity("/api/wallets/" + UUID.randomUUID(), ApiError.class);
		assertThat(missing.getStatusCode().value()).isEqualTo(404);
		assertThat(missing.getBody()).isNotNull();
		assertThat(missing.getBody().code()).isEqualTo(ErrorCodes.WALLET_NOT_FOUND);

		ResponseEntity<ApiError> badId = http.getForEntity("/api/wallets/not-a-uuid", ApiError.class);
		assertThat(badId.getStatusCode().value()).isEqualTo(404);
		assertThat(badId.getBody()).isNotNull();
		assertThat(badId.getBody().code()).isEqualTo(ErrorCodes.WALLET_NOT_FOUND);

		ResponseEntity<ApiError> missingName = http.getForEntity("/api/wallets/by-username/no_such_user",
				ApiError.class);
		assertThat(missingName.getStatusCode().value()).isEqualTo(404);
		assertThat(missingName.getBody()).isNotNull();
		assertThat(missingName.getBody().code()).isEqualTo(ErrorCodes.WALLET_NOT_FOUND);
	}

}
