package com.conceptgroup.wallet.wallet;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateWalletRequest(
		@NotBlank(message = "Username is required.")
		@Size(max = 30, message = "Username must be at most 30 characters.")
		String username,

		@NotBlank(message = "Full name is required.")
		@Size(max = 100, message = "Full name must be at most 100 characters.")
		String fullName) {
}
