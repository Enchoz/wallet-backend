package com.conceptgroup.wallet.wallet;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/wallets")
public class WalletController {

	private final WalletService wallets;

	public WalletController(WalletService wallets) {
		this.wallets = wallets;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public WalletResponse create(@Valid @RequestBody CreateWalletRequest request) {
		return wallets.create(request);
	}

	@GetMapping
	public List<WalletResponse> list() {
		return wallets.list();
	}

	@GetMapping("/by-username/{username}")
	public WalletResponse getByUsername(@PathVariable String username) {
		return wallets.getByUsername(username);
	}

	@GetMapping("/{id}")
	public WalletResponse getById(@PathVariable UUID id) {
		return wallets.getById(id);
	}

}
