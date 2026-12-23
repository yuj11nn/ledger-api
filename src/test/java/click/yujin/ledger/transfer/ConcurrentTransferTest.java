package click.yujin.ledger.transfer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import click.yujin.ledger.IntegrationTest;
import click.yujin.ledger.account.AccountService;
import click.yujin.ledger.common.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/** Many threads hit the same accounts at once. Without row locks these tests fail. */
@IntegrationTest
class ConcurrentTransferTest {

	@Autowired
	AccountService accounts;

	@Autowired
	TransferService transfers;

	@Autowired
	JdbcTemplate jdbc;

	@AfterEach
	void ledgerIsBalanced() {
		assertThat(jdbc.queryForObject("select coalesce(sum(amount), 0) from postings", Long.class))
			.as("sum of all postings").isZero();
		assertThat(jdbc.queryForObject("""
				select count(*) from accounts a
				where a.balance <> (select coalesce(sum(p.amount), 0) from postings p where p.account_id = a.id)
				""", Long.class)).as("accounts whose balance differs from their journal").isZero();
	}

	@Test
	void parallelTransfersDoNotLoseUpdates() throws Exception {
		UUID alice = accountWith(10_000);
		UUID bob = accountWith(0);
		runInParallel(200, i -> transfers.transfer(alice, bob, 10, key()));
		assertThat(balance(alice)).isEqualTo(8_000);
		assertThat(balance(bob)).isEqualTo(2_000);
	}

	@Test
	void oppositeTransfersDoNotDeadlock() throws Exception {
		UUID alice = accountWith(10_000);
		UUID bob = accountWith(10_000);
		runInParallel(200, i -> i % 2 == 0 ? transfers.transfer(alice, bob, 10, key())
				: transfers.transfer(bob, alice, 10, key()));
		assertThat(balance(alice)).isEqualTo(10_000);
		assertThat(balance(bob)).isEqualTo(10_000);
	}

	@Test
	void accountCannotBeOverdrawnByParallelTransfers() throws Exception {
		UUID alice = accountWith(100);
		UUID bob = accountWith(0);
		List<Boolean> results = runInParallel(50, i -> {
			try {
				transfers.transfer(alice, bob, 30, key());
				return true;
			}
			catch (BusinessException ex) {
				return false;
			}
		});
		assertThat(results).filteredOn(success -> success).hasSize(3);
		assertThat(balance(alice)).isEqualTo(10);
	}

	@Test
	void parallelRetriesWithTheSameKeyMoveMoneyOnce() throws Exception {
		UUID alice = accountWith(1_000);
		UUID bob = accountWith(0);
		String key = key();
		List<TransferResult> results = runInParallel(30, i -> transfers.transfer(alice, bob, 100, key));
		assertThat(balance(bob)).isEqualTo(100);
		assertThat(results).filteredOn(result -> !result.replayed()).hasSize(1);
		assertThat(results).extracting(result -> result.transfer().getId()).containsOnly(
				results.getFirst().transfer().getId());
	}

	private UUID accountWith(long amount) {
		UUID id = accounts.create("Test", "EUR").getId();
		if (amount > 0) {
			transfers.deposit(id, amount, key());
		}
		return id;
	}

	private long balance(UUID id) {
		return accounts.get(id).getBalance();
	}

	private static String key() {
		return UUID.randomUUID().toString();
	}

	/** Starts all tasks at the same moment and fails if any of them throws. */
	private static <T> List<T> runInParallel(int count, IndexedTask<T> task) throws Exception {
		CountDownLatch start = new CountDownLatch(1);
		try (ExecutorService executor = Executors.newFixedThreadPool(count)) {
			List<Future<T>> futures = new ArrayList<>();
			for (int i = 0; i < count; i++) {
				int index = i;
				futures.add(executor.submit((Callable<T>) () -> {
					start.await();
					return task.run(index);
				}));
			}
			start.countDown();
			List<T> results = new ArrayList<>();
			for (Future<T> future : futures) {
				results.add(future.get());
			}
			return results;
		}
	}

	private interface IndexedTask<T> {

		T run(int index) throws Exception;

	}

}
