package com.conceptgroup.wallet.money;

import java.math.BigDecimal;

import com.conceptgroup.wallet.common.ApiException;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/**
 * Accepts a JSON number or a numeric string so clients can send {@code 10.50} or {@code "10.50"}.
 */
public class FlexibleDecimalDeserializer extends ValueDeserializer<BigDecimal> {

	@Override
	public BigDecimal deserialize(JsonParser parser, DeserializationContext context) {
		JsonToken token = parser.currentToken();
		if (token == JsonToken.VALUE_NUMBER_INT || token == JsonToken.VALUE_NUMBER_FLOAT) {
			return parser.getDecimalValue();
		}
		if (token == JsonToken.VALUE_STRING) {
			String text = parser.getString();
			if (text == null || text.isBlank()) {
				throw ApiException.validation("amount", "Amount is required.");
			}
			try {
				return new BigDecimal(text.trim());
			}
			catch (NumberFormatException ex) {
				throw ApiException.validation("amount", "Amount must be a number.");
			}
		}
		if (token == JsonToken.VALUE_NULL) {
			return null;
		}
		throw ApiException.validation("amount", "Amount must be a number.");
	}

}
