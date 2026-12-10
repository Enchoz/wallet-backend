package com.conceptgroup.wallet.ledger;

import java.util.List;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.conceptgroup.wallet.idempotency.IdempotencyKeys;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/wallets")
public class LedgerController {

	private final LedgerService ledger;

	public LedgerController(LedgerService ledger) {
		this.ledger = ledger;
	}

	@PostMapping("/{id}/funds")
	public ResponseEntity<String> fund(
			@PathVariable UUID id,
			@RequestHeader(IdempotencyKeys.HEADER) String idempotencyKey,
			@Valid @RequestBody FundRequest request) {
		return toResponse(ledger.fund(id, idempotencyKey, request));
	}

	@PostMapping("/{id}/debits")
	public ResponseEntity<String> debit(
			@PathVariable UUID id,
			@RequestHeader(IdempotencyKeys.HEADER) String idempotencyKey,
			@Valid @RequestBody DebitRequest request,
			HttpServletRequest httpRequest) {
		return toResponse(ledger.debit(id, idempotencyKey, request, httpRequest.getRequestURI()));
	}

	@GetMapping("/{id}/transactions")
	public List<TransactionResponse> history(@PathVariable UUID id) {
		return ledger.history(id);
	}

	private static ResponseEntity<String> toResponse(StoredResponse response) {
		return ResponseEntity.status(response.status())
				.contentType(MediaType.APPLICATION_JSON)
				.body(response.body());
	}

}
