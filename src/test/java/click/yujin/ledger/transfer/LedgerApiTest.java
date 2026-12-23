package click.yujin.ledger.transfer;

import java.util.Map;
import java.util.UUID;

import click.yujin.ledger.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

/** Checks the HTTP contract: statuses, bodies and errors. */
@IntegrationTest
class LedgerApiTest {

	@LocalServerPort
	int port;

	@Autowired
	JdbcTemplate jdbc;

	RestTestClient client;

	@BeforeEach
	void setUp() {
		client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port + "/api/v1").build();
	}

	@Test
	void createsAndReturnsAccount() {
		String id = createAccount("BYN");
		client.get().uri("/accounts/{id}", id).exchange().expectStatus().isOk()
			.expectBody()
			.jsonPath("$.ownerName").isEqualTo("Alice")
			.jsonPath("$.currency").isEqualTo("BYN")
			.jsonPath("$.balance").isEqualTo(0);
	}

	@Test
	void rejectsInvalidAccount() {
		client.post().uri("/accounts").body(Map.of("ownerName", " ", "currency", "byn")).exchange()
			.expectStatus().isBadRequest()
			.expectBody()
			.jsonPath("$.errors.ownerName").exists()
			.jsonPath("$.errors.currency").exists();
	}

	@Test
	void rejectsUnsupportedCurrency() {
		client.post().uri("/accounts").body(Map.of("ownerName", "Alice", "currency", "XXX")).exchange()
			.expectStatus().isEqualTo(422);
	}

	@Test
	void unknownAccountIsNotFound() {
		client.get().uri("/accounts/{id}", UUID.randomUUID()).exchange().expectStatus().isNotFound();
	}

	@Test
	void transferMovesMoneyAndWritesStatement() {
		String alice = createAccount("BYN");
		String bob = createAccount("BYN");
		deposit(alice, 1000);

		transfer(alice, bob, 300, key()).expectStatus().isCreated()
			.expectHeader().exists("Location")
			.expectBody().jsonPath("$.amount").isEqualTo(300);

		assertBalance(alice, 700);
		assertBalance(bob, 300);
		client.get().uri("/accounts/{id}/postings?limit=1", alice).exchange().expectStatus().isOk()
			.expectBody()
			.jsonPath("$.length()").isEqualTo(1)
			.jsonPath("$[0].amount").isEqualTo(-300)
			.jsonPath("$[0].balanceAfter").isEqualTo(700);
	}

	@Test
	void rejectsTransferWithoutEnoughMoney() {
		String alice = createAccount("BYN");
		String bob = createAccount("BYN");
		deposit(alice, 100);
		transfer(alice, bob, 101, key()).expectStatus().isEqualTo(422);
		assertBalance(alice, 100);
		assertBalance(bob, 0);
	}

	@Test
	void rejectsImpossibleTransfers() {
		String alice = createAccount("BYN");
		String usd = createAccount("USD");
		deposit(alice, 100);
		transfer(alice, alice, 10, key()).expectStatus().isEqualTo(422);
		transfer(alice, usd, 10, key()).expectStatus().isEqualTo(422);
		transfer(alice, usd, -10, key()).expectStatus().isBadRequest();
		transfer(alice, UUID.randomUUID().toString(), 10, key()).expectStatus().isNotFound();
	}

	@Test
	void clientCannotTakeMoneyFromSystemAccount() {
		String alice = createAccount("BYN");
		String system = jdbc.queryForObject("select id from accounts where type = 'SYSTEM' and currency = 'BYN'",
				String.class);
		transfer(system, alice, 1000, key()).expectStatus().isNotFound();
		assertBalance(alice, 0);
	}

	@Test
	void repeatedRequestDoesNotMoveMoneyTwice() {
		String alice = createAccount("BYN");
		String bob = createAccount("BYN");
		deposit(alice, 1000);
		String key = key();
		transfer(alice, bob, 100, key).expectStatus().isCreated();
		transfer(alice, bob, 100, key).expectStatus().isOk();
		assertBalance(bob, 100);
		// same key, different amount: a client bug that must not be hidden
		transfer(alice, bob, 200, key).expectStatus().isEqualTo(409);
		assertBalance(bob, 100);
	}

	@Test
	void idempotencyKeyIsRequired() {
		client.post().uri("/deposits").body(Map.of("accountId", createAccount("BYN"), "amount", 100)).exchange()
			.expectStatus().isBadRequest();
	}

	private String createAccount(String currency) {
		Map<?, ?> body = client.post().uri("/accounts").body(Map.of("ownerName", "Alice", "currency", currency))
			.exchange().expectStatus().isCreated().expectBody(Map.class).returnResult().getResponseBody();
		assertThat(body).isNotNull();
		return (String) body.get("id");
	}

	private void deposit(String accountId, long amount) {
		client.post().uri("/deposits").header("Idempotency-Key", key())
			.body(Map.of("accountId", accountId, "amount", amount)).exchange().expectStatus().isCreated();
	}

	private RestTestClient.ResponseSpec transfer(String from, String to, long amount, String key) {
		return client.post().uri("/transfers").header("Idempotency-Key", key)
			.body(Map.of("fromAccountId", from, "toAccountId", to, "amount", amount)).exchange();
	}

	private void assertBalance(String accountId, long expected) {
		client.get().uri("/accounts/{id}", accountId).exchange().expectBody().jsonPath("$.balance")
			.isEqualTo((int) expected);
	}

	private static String key() {
		return UUID.randomUUID().toString();
	}

}
