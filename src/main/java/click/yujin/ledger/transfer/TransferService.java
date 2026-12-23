package click.yujin.ledger.transfer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import click.yujin.ledger.account.Account;
import click.yujin.ledger.account.AccountRepository;
import click.yujin.ledger.account.AccountService;
import click.yujin.ledger.account.AccountType;
import click.yujin.ledger.common.BusinessException;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferService {

	private final AccountRepository accounts;

	private final TransferRepository transfers;

	private final PostingRepository postings;

	TransferService(AccountRepository accounts, TransferRepository transfers, PostingRepository postings) {
		this.accounts = accounts;
		this.transfers = transfers;
		this.postings = postings;
	}

	/** Moves money between two customer accounts. */
	@Transactional
	public TransferResult transfer(UUID fromId, UUID toId, long amount, String idempotencyKey) {
		if (fromId.equals(toId)) {
			throw new BusinessException(HttpStatus.UNPROCESSABLE_CONTENT, "Cannot transfer to the same account");
		}
		return execute(TransferType.TRANSFER, fromId, toId, amount, idempotencyKey);
	}

	/** Brings money into the ledger: a transfer from the system account of the same currency. */
	@Transactional
	public TransferResult deposit(UUID accountId, long amount, String idempotencyKey) {
		String currency = accounts.findCurrencyById(accountId).orElseThrow(() -> AccountService.notFound(accountId));
		UUID systemId = accounts.findSystemAccountId(currency).orElseThrow();
		if (systemId.equals(accountId)) {
			throw AccountService.notFound(accountId);
		}
		return execute(TransferType.DEPOSIT, systemId, accountId, amount, idempotencyKey);
	}

	private TransferResult execute(TransferType type, UUID fromId, UUID toId, long amount, String idempotencyKey) {
		// 1. Lock both accounts. From here on nobody else can change these balances until we commit.
		List<Account> locked = accounts.lockAllByIds(List.of(fromId, toId));
		Account from = find(locked, fromId);
		Account to = find(locked, toId);

		// 2. Check the key only after the lock: a parallel retry waits above and then sees the committed transfer.
		Optional<Transfer> existing = transfers.findByIdempotencyKey(idempotencyKey);
		if (existing.isPresent()) {
			if (!existing.get().isSameOperation(type, fromId, toId, amount)) {
				throw new BusinessException(HttpStatus.CONFLICT,
						"Idempotency key was already used for a different request");
			}
			return new TransferResult(existing.get(), true);
		}

		// 3. Clients must not be able to take money from a system account directly.
		if (type == TransferType.TRANSFER) {
			requireCustomer(from);
			requireCustomer(to);
		}
		if (!from.getCurrency().equals(to.getCurrency())) {
			throw new BusinessException(HttpStatus.UNPROCESSABLE_CONTENT, "Accounts have different currencies");
		}

		// 4. Change balances and write the journal. All of it commits or rolls back together.
		from.debit(amount);
		to.credit(amount);
		Transfer transfer = transfers
			.save(new Transfer(type, fromId, toId, amount, from.getCurrency(), idempotencyKey));
		postings.save(new Posting(transfer, from, -amount));
		postings.save(new Posting(transfer, to, amount));
		return new TransferResult(transfer, false);
	}

	@Transactional(readOnly = true)
	public Transfer get(UUID id) {
		return transfers.findById(id)
			.orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Transfer " + id + " not found"));
	}

	/** Account statement, newest first. Pass the id of the last posting you have seen to get the next page. */
	@Transactional(readOnly = true)
	public List<Posting> statement(UUID accountId, Long before, int limit) {
		if (!accounts.existsById(accountId)) {
			throw AccountService.notFound(accountId);
		}
		long beforeId = before == null ? Long.MAX_VALUE : before;
		return postings.findByAccountIdAndIdLessThanOrderByIdDesc(accountId, beforeId, Limit.of(limit));
	}

	private static Account find(List<Account> locked, UUID id) {
		return locked.stream()
			.filter(account -> account.getId().equals(id))
			.findFirst()
			.orElseThrow(() -> AccountService.notFound(id));
	}

	private static void requireCustomer(Account account) {
		if (account.getType() != AccountType.CUSTOMER) {
			throw AccountService.notFound(account.getId());
		}
	}

}
