package click.yujin.ledger.account;

import click.yujin.ledger.common.BusinessException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class AccountTest {

	private final Account customer = new Account(AccountType.CUSTOMER, "Alice", "BYN");

	@Test
	void creditAndDebitChangeBalance() {
		customer.credit(1000);
		customer.debit(300);
		assertThat(customer.getBalance()).isEqualTo(700);
	}

	@Test
	void customerCanSpendEverythingButNotMore() {
		customer.credit(100);
		customer.debit(100);
		assertThat(customer.getBalance()).isZero();
		assertThatExceptionOfType(BusinessException.class).isThrownBy(() -> customer.debit(1));
		assertThat(customer.getBalance()).isZero();
	}

	@Test
	void systemAccountMayGoNegative() {
		Account system = new Account(AccountType.SYSTEM, "External funds", "BYN");
		system.debit(500);
		assertThat(system.getBalance()).isEqualTo(-500);
	}

	@Test
	void amountMustBePositive() {
		assertThatIllegalArgumentException().isThrownBy(() -> customer.credit(0));
		assertThatIllegalArgumentException().isThrownBy(() -> customer.debit(-5));
	}

}
