package click.yujin.ledger.transfer;

import java.time.Instant;
import java.util.UUID;

import click.yujin.ledger.account.Account;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One line of the journal: how a transfer changed one account. Never updated or deleted. */
@Entity
@Table(name = "postings")
public class Posting {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private UUID transferId;

	private UUID accountId;

	/** Negative for the sender, positive for the receiver. */
	private long amount;

	private long balanceAfter;

	private Instant createdAt;

	protected Posting() {
		// required by JPA
	}

	/** Call it after the account balance has been changed. */
	Posting(Transfer transfer, Account account, long amount) {
		this.transferId = transfer.getId();
		this.accountId = account.getId();
		this.amount = amount;
		this.balanceAfter = account.getBalance();
		this.createdAt = transfer.getCreatedAt();
	}

	public Long getId() {
		return id;
	}

	public UUID getTransferId() {
		return transferId;
	}

	public long getAmount() {
		return amount;
	}

	public long getBalanceAfter() {
		return balanceAfter;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
