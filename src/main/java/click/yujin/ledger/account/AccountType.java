package click.yujin.ledger.account;

public enum AccountType {

	/** Belongs to a client, the balance can never be negative. */
	CUSTOMER,

	/** Represents money outside the ledger, the balance goes negative when clients deposit funds. */
	SYSTEM

}
