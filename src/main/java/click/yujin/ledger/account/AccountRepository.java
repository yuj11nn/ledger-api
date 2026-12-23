package click.yujin.ledger.account;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AccountRepository extends JpaRepository<Account, UUID> {

	/**
	 * Locks the rows until the end of the transaction. ORDER BY makes every transaction take locks in the
	 * same order, so transfers A -> B and B -> A wait for each other instead of deadlocking.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Account a where a.id in :ids order by a.id")
	List<Account> lockAllByIds(Collection<UUID> ids);

	// The two queries below return plain values, not entities. An entity loaded before the lock would stay
	// in the persistence context, and the locking query would hand back its stale balance.

	@Query("select a.currency from Account a where a.id = :id")
	Optional<String> findCurrencyById(UUID id);

	@Query("select a.id from Account a where a.type = click.yujin.ledger.account.AccountType.SYSTEM and a.currency = :currency")
	Optional<UUID> findSystemAccountId(String currency);

}
