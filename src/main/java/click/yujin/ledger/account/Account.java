package click.yujin.ledger.account;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import click.yujin.ledger.common.BusinessException;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.http.HttpStatus;

@Entity
@Table(name = "accounts")
public class Account {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Enumerated(EnumType.STRING)
	private AccountType type;

	private String ownerName;

	private String currency;

	/** In minor units: 1050 means 10.50. */
	private long balance;

	private Instant createdAt;

	protected Account() {
		// required by JPA
	}

	public Account(AccountType type, String ownerName, String currency) {
		this.type = type;
		this.ownerName = ownerName;
		this.currency = currency;
		// PostgreSQL keeps microseconds, so drop the nanoseconds right away
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	/** Takes money from the account. There is no setBalance on purpose: rules live next to the data. */
	public void debit(long amount) {
		requirePositive(amount);
		if (type == AccountType.CUSTOMER && balance < amount) {
			throw new BusinessException(HttpStatus.UNPROCESSABLE_CONTENT, "Insufficient funds on account " + id);
		}
		balance = Math.subtractExact(balance, amount);
	}

	/** Adds money to the account. */
	public void credit(long amount) {
		requirePositive(amount);
		balance = Math.addExact(balance, amount);
	}

	private static void requirePositive(long amount) {
		if (amount <= 0) {
			throw new IllegalArgumentException("Amount must be positive: " + amount);
		}
	}

	public UUID getId() {
		return id;
	}

	public AccountType getType() {
		return type;
	}

	public String getOwnerName() {
		return ownerName;
	}

	public String getCurrency() {
		return currency;
	}

	public long getBalance() {
		return balance;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
