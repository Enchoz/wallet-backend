package com.conceptgroup.wallet.wallet;

import java.util.List;
import java.util.UUID;

public interface WalletService {

	WalletResponse create(CreateWalletRequest request);

	List<WalletResponse> list();

	WalletResponse getById(UUID id);

	WalletResponse getByUsername(String username);

}
