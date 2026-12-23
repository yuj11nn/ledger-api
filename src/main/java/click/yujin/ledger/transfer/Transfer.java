package click.yujin.ledger.transfer;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "transfers")
public class Transfer {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Enumerated(EnumType.STRING)
	private TransferType type;

	private UUID fromAccountId;

	private UUID toAccountId;

	private long amount;

	private String currency;

	private String idempotencyKey;

	private Instant createdAt;

	protected Transfer() {
		// required by JPA
	}

	Transfer(TransferType type, UUID fromAccountId, UUID toAccountId, long amount, String currency,
			String idempotencyKey) {
		this.type = type;
		this.fromAccountId = fromAccountId;
		this.toAccountId = toAccountId;
		this.amount = amount;
		this.currency = currency;
		this.idempotencyKey = idempotencyKey;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	/** True if a repeated request asks for exactly the same operation. */
	boolean isSameOperation(TransferType type, UUID fromAccountId, UUID toAccountId, long amount) {
		return this.type == type && this.fromAccountId.equals(fromAccountId) && this.toAccountId.equals(toAccountId)
				&& this.amount == amount;
	}

	public UUID getId() {
		return id;
	}

	public TransferType getType() {
		return type;
	}

	public UUID getFromAccountId() {
		return fromAccountId;
	}

	public UUID getToAccountId() {
		return toAccountId;
	}

	public long getAmount() {
		return amount;
	}

	public String getCurrency() {
		return currency;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
