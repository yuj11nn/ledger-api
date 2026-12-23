package click.yujin.ledger.account;

import java.util.UUID;

import click.yujin.ledger.common.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

	private final AccountRepository accounts;

	AccountService(AccountRepository accounts) {
		this.accounts = accounts;
	}

	@Transactional
	public Account create(String ownerName, String currency) {
		if (accounts.findSystemAccountId(currency).isEmpty()) {
			throw new BusinessException(HttpStatus.UNPROCESSABLE_CONTENT, "Unsupported currency " + currency);
		}
		return accounts.save(new Account(AccountType.CUSTOMER, ownerName, currency));
	}

	@Transactional(readOnly = true)
	public Account get(UUID id) {
		return accounts.findById(id).orElseThrow(() -> notFound(id));
	}

	public static BusinessException notFound(UUID id) {
		return new BusinessException(HttpStatus.NOT_FOUND, "Account " + id + " not found");
	}

}
