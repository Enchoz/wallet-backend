package com.conceptgroup.wallet.ledger;

import java.math.BigDecimal;

import com.conceptgroup.wallet.money.FlexibleDecimalDeserializer;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;

public record FundRequest(
		@NotNull(message = "Amount is required.")
		@JsonDeserialize(using = FlexibleDecimalDeserializer.class)
		BigDecimal amount,

		@Size(max = 255, message = "Description must be at most 255 characters.")
		String description) {
}
