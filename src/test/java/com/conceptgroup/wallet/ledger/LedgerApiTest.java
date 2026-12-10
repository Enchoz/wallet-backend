package com.conceptgroup.wallet.ledger;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import com.conceptgroup.wallet.common.ApiError;
import com.conceptgroup.wallet.common.ErrorCodes;
import com.conceptgroup.wallet.support.ApiTestBase;
import com.conceptgroup.wallet.wallet.WalletResponse;

class LedgerApiTest extends ApiTestBase {

	@Test
	void debitLargerThanBalanceIsRejectedAndLeavesHistoryUnchanged() {
		WalletResponse wallet = createWallet();
		ResponseEntity<String> funded = fund(wallet.id(), "100.00", "fund-100");
		assertThat(funded.getStatusCode().value()).isEqualTo(201);

		ResponseEntity<String> debit = debit(wallet.id(), "100.01", "debit-over");
		assertThat(debit.getStatusCode().value()).isEqualTo(422);
		ApiError error = readError(debit);
		assertThat(error.code()).isEqualTo(ErrorCodes.INSUFFICIENT_FUNDS);

		assertThat(getWallet(wallet.id()).balance()).isEqualTo("100.00");

		ResponseEntity<TransactionResponse[]> history = history(wallet.id());
		assertThat(history.getStatusCode().value()).isEqualTo(200);
		assertThat(history.getBody()).hasSize(1);
		assertThat(history.getBody()[0].type()).isEqualTo("FUND");
		assertThat(history.getBody()[0].amount()).isEqualTo("100.00");
	}

	@Test
	void replayingAFundCreditsOnce() {
		WalletResponse wallet = createWallet();
		ResponseEntity<String> first = fund(wallet.id(), "50.00", "key-1");
		assertThat(first.getStatusCode().value()).isEqualTo(201);
		TransactionResponse created = readTransaction(first);

		ResponseEntity<String> replay = fund(wallet.id(), "50.00", "key-1");
		assertThat(replay.getStatusCode().value()).isEqualTo(201);
		assertThat(replay.getBody()).isEqualTo(first.getBody());
		assertThat(readTransaction(replay).id()).isEqualTo(created.id());

		assertThat(getWallet(wallet.id()).balance()).isEqualTo("50.00");
		assertThat(history(wallet.id()).getBody()).hasSize(1);

		ResponseEntity<String> reused = fund(wallet.id(), "40.00", "key-1");
		assertThat(reused.getStatusCode().value()).isEqualTo(409);
		assertThat(readError(reused).code()).isEqualTo(ErrorCodes.IDEMPOTENCY_KEY_REUSED);
		assertThat(getWallet(wallet.id()).balance()).isEqualTo("50.00");
	}

	@Test
	void concurrentDebitsCannotOverdrawTheWallet() throws Exception {
		WalletResponse wallet = createWallet();
		assertThat(fund(wallet.id(), "100.00", "fund-seed").getStatusCode().value()).isEqualTo(201);

		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService pool = Executors.newFixedThreadPool(2);
		try {
			Future<ResponseEntity<String>> first = pool.submit(() -> {
				ready.countDown();
				if (!start.await(10, TimeUnit.SECONDS)) {
					throw new IllegalStateException("Timed out waiting to start the debit.");
				}
				return debit(wallet.id(), "80.00", "debit-a");
			});
			Future<ResponseEntity<String>> second = pool.submit(() -> {
				ready.countDown();
				if (!start.await(10, TimeUnit.SECONDS)) {
					throw new IllegalStateException("Timed out waiting to start the debit.");
				}
				return debit(wallet.id(), "80.00", "debit-b");
			});

			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			start.countDown();

			List<Integer> statuses = List.of(
					first.get(30, TimeUnit.SECONDS).getStatusCode().value(),
					second.get(30, TimeUnit.SECONDS).getStatusCode().value());
			assertThat(statuses).containsExactlyInAnyOrder(201, 422);

			ResponseEntity<String> rejected = statuses.get(0) == 422
					? first.get()
					: second.get();
			assertThat(readError(rejected).code()).isEqualTo(ErrorCodes.INSUFFICIENT_FUNDS);
		}
		finally {
			pool.shutdownNow();
		}

		assertThat(getWallet(wallet.id()).balance()).isEqualTo("20.00");
		TransactionResponse[] rows = history(wallet.id()).getBody();
		assertThat(rows).hasSize(2);
		assertThat(rows[0].type()).isEqualTo("DEBIT");
		assertThat(rows[1].type()).isEqualTo("FUND");
	}

	@Test
	void historyIsNewestFirstAndUnknownWalletIsNotFound() {
		WalletResponse wallet = createWallet();
		assertThat(fund(wallet.id(), "10.50", "hist-fund").getStatusCode().value()).isEqualTo(201);
		assertThat(debit(wallet.id(), "4.00", "hist-debit").getStatusCode().value()).isEqualTo(201);

		ResponseEntity<TransactionResponse[]> history = history(wallet.id());
		assertThat(history.getStatusCode().value()).isEqualTo(200);
		assertThat(history.getBody()).hasSize(2);
		assertThat(history.getBody()[0].type()).isEqualTo("DEBIT");
		assertThat(history.getBody()[0].amount()).isEqualTo("4.00");
		assertThat(history.getBody()[0].balanceAfter()).isEqualTo("6.50");
		assertThat(history.getBody()[1].type()).isEqualTo("FUND");
		assertThat(history.getBody()[1].amount()).isEqualTo("10.50");

		ResponseEntity<ApiError> missing = http.getForEntity(
				"/api/wallets/" + UUID.randomUUID() + "/transactions",
				ApiError.class);
		assertThat(missing.getStatusCode().value()).isEqualTo(404);
		assertThat(missing.getBody()).isNotNull();
		assertThat(missing.getBody().code()).isEqualTo(ErrorCodes.WALLET_NOT_FOUND);
	}

	@Test
	void fundRequiresIdempotencyKey() {
		WalletResponse wallet = createWallet();
		ResponseEntity<String> response = postJson("/api/wallets/" + wallet.id() + "/funds", Map.of("amount", "1.00"),
				null);
		assertThat(response.getStatusCode().value()).isEqualTo(400);
		assertThat(readError(response).code()).isEqualTo(ErrorCodes.IDEMPOTENCY_KEY_REQUIRED);
	}

}
