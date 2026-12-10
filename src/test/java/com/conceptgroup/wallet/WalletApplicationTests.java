package com.conceptgroup.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.ResultSet;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(PostgresTestConfig.class)
class WalletApplicationTests {

	@Autowired
	private DataSource dataSource;

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void contextLoadsAndFlywayCreatesTheTables() throws Exception {
		assertThat(tableExists("wallets")).isTrue();
		assertThat(tableExists("wallet_transactions")).isTrue();
		assertThat(tableExists("idempotency_records")).isTrue();
		Integer checks = jdbc.queryForObject("""
				SELECT count(*)
				FROM pg_constraint
				WHERE conname IN ('wallets_balance_non_negative', 'wallet_transactions_amount_positive')
				""", Integer.class);
		assertThat(checks).isEqualTo(2);
	}

	private boolean tableExists(String table) throws Exception {
		try (Connection connection = dataSource.getConnection();
				ResultSet tables = connection.getMetaData().getTables(null, "public", table, new String[] { "TABLE" })) {
			return tables.next();
		}
	}

}
