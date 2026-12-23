package click.yujin.ledger.transfer;

/** @param replayed true if the operation had already been done by an earlier request with the same key */
public record TransferResult(Transfer transfer, boolean replayed) {
}
