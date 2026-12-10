package com.conceptgroup.wallet.ledger;

import java.math.BigDecimal;

import com.conceptgroup.wallet.money.FlexibleDecimalDeserializer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;

public record DebitRequest(
		@NotNull(message = "Amount is required.")
		@JsonDeserialize(using = FlexibleDecimalDeserializer.class)
		BigDecimal amount,

		@NotBlank(message = "Merchant is required.")
		@Size(max = 100, message = "Merchant must be at most 100 characters.")
		String merchant,

		@NotBlank(message = "Card last 4 is required.")
		@Pattern(regexp = "^[0-9]{4}$", message = "Card last 4 must be exactly four digits.")
		String cardLast4,

		@Size(max = 255, message = "Description must be at most 255 characters.")
		String description) {
}
