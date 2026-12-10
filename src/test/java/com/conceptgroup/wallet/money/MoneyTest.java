package com.conceptgroup.wallet.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.conceptgroup.wallet.common.ApiException;

class MoneyTest {

	@Test
	void parsesTwoDecimalNairaAsKobo() {
		assertThat(Money.parse(new BigDecimal("10.50")).kobo()).isEqualTo(1050L);
		assertThat(Money.parse(new BigDecimal("10.500")).kobo()).isEqualTo(1050L);
		assertThat(Money.parse(new BigDecimal("10")).kobo()).isEqualTo(1000L);
		assertThat(Money.parse(new BigDecimal("0.01")).kobo()).isEqualTo(1L);
		assertThat(Money.parse(new BigDecimal("1000000.00")).kobo()).isEqualTo(Money.MAX_KOBO);
	}

	@Test
	void formatsStoredKoboWithTwoDecimals() {
		assertThat(Money.ofKobo(0).toNairaString()).isEqualTo("0.00");
		assertThat(Money.ofKobo(1050).toNairaString()).isEqualTo("10.50");
	}

	@Test
	void rejectsNullZeroNegativeExtraScaleAndAboveCap() {
		assertRejected(null, "required");
		assertRejected(new BigDecimal("0"), "greater than zero");
		assertRejected(new BigDecimal("-1"), "greater than zero");
		assertRejected(new BigDecimal("10.005"), "2 decimal places");
		assertRejected(new BigDecimal("1000000.01"), "1000000.00");
	}

	private static void assertRejected(BigDecimal naira, String messagePart) {
		assertThatThrownBy(() -> Money.parse(naira))
			.isInstanceOf(ApiException.class)
			.hasMessageContaining(messagePart)
			.extracting(ex -> ((ApiException) ex).code())
			.isEqualTo("VALIDATION_ERROR");
	}

}
