package pk.edu.giki.microlend.ledger;

import java.util.Objects;

/**
 * Decorator that runs the wrapped posting as one {@link PostingTransaction}
 * (DEF-022, DEF-011, CAPA-004; M1 section 3.6).
 *
 * <p>Wrapped directly around {@link CoreRepaymentPoster}, it makes the loan read,
 * the allocation, the ledger lines and the loan save one unit: with the SQLite
 * transaction, another process posting to the same loan waits for the write lock
 * instead of saving a balance computed from a stale read. In the production chains
 * it sits inside {@code LockingPoster}, which keeps tellers and end of day in this
 * process apart; the transaction does the same across processes.</p>
 */
public final class TransactionalPoster extends RepaymentPosterDecorator {

    private final PostingTransaction transaction;

    /**
     * Wraps a poster.
     *
     * @param wrapped the poster to run inside the transaction, normally the core poster
     * @param transaction the transaction each posting runs in
     * @throws NullPointerException if either argument is null
     */
    public TransactionalPoster(final RepaymentPoster wrapped, final PostingTransaction transaction) {
        super(wrapped);
        this.transaction = Objects.requireNonNull(transaction, "posting transaction is required");
    }

    @Override
    public PostingResult post(final RepaymentCommand command) {
        return transaction.run(() -> super.post(command));
    }
}
