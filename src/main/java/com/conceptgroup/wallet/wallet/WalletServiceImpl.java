package com.conceptgroup.wallet.wallet;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.conceptgroup.wallet.common.ApiException;
import com.conceptgroup.wallet.common.ErrorCodes;
import com.conceptgroup.wallet.common.Text;

@Service
public class WalletServiceImpl implements WalletService {

	private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_]{3,30}$");

	private final WalletRepository wallets;
	private final Clock clock;

	public WalletServiceImpl(WalletRepository wallets, Clock clock) {
		this.wallets = wallets;
		this.clock = clock;
	}

	@Override
	@Transactional
	public WalletResponse create(CreateWalletRequest request) {
		String username = requireUsername(request.username());
		String fullName = requireFullName(request.fullName());
		Wallet wallet = Wallet.open(UUID.randomUUID(), username, fullName, clock.instant());
		try {
			wallets.saveAndFlush(wallet);
		}
		catch (DataIntegrityViolationException ex) {
			throw ApiException.conflict(ErrorCodes.USERNAME_TAKEN, "Username is already taken.");
		}
		return WalletResponse.from(wallet);
	}

	@Override
	@Transactional(readOnly = true)
	public List<WalletResponse> list() {
		return wallets.findAllByOrderByCreatedAtDescIdDesc().stream()
				.map(WalletResponse::from)
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public WalletResponse getById(UUID id) {
		return WalletResponse.from(requireById(id));
	}

	@Override
	@Transactional(readOnly = true)
	public WalletResponse getByUsername(String username) {
		return wallets.findByUsername(username)
				.map(WalletResponse::from)
				.orElseThrow(() -> ApiException.notFound("Wallet not found."));
	}

	private Wallet requireById(UUID id) {
		return wallets.findById(id)
				.orElseThrow(() -> ApiException.notFound("Wallet not found."));
	}

	private static String requireUsername(String raw) {
		String username = Text.trimToNull(raw);
		if (username == null || !USERNAME.matcher(username).matches()) {
			throw ApiException.validation("username",
					"Username must be 3–30 letters, digits, or underscores.");
		}
		return username;
	}

	private static String requireFullName(String raw) {
		String fullName = Text.trimToNull(raw);
		if (fullName == null || fullName.length() > 100) {
			throw ApiException.validation("fullName", "Full name is required and must be at most 100 characters.");
		}
		return fullName;
	}

}
