package pk.edu.giki.microlend.ledger;

import java.util.function.Supplier;

/**
 * Runs one posting as a single unit of work (M1 section 3.6, DEF-022, CAPA-004).
 *
 * <p>The poster reads the loan, allocates, writes the ledger lines and saves the
 * loan inside {@link #run}. A database implementation opens one write transaction
 * around all of it, so a second process posting to the same loan waits instead of
 * overwriting the balance with a stale one. The ledger module declares the role;
 * {@code persistence} implements it, so the ledger stays free of SQL.</p>
 */
public interface PostingTransaction {

    /** No transaction: the work runs as it is. For in-memory stores and unit tests. */
    PostingTransaction NONE = new PostingTransaction() {
        @Override
        public <T> T run(final Supplier<T> work) {
            return work.get();
        }
    };

    /**
     * Runs the work as one unit: either everything it wrote is kept or nothing is.
     *
     * @param work the posting
     * @param <T> what the posting returns
     * @return the work's result
     */
    <T> T run(Supplier<T> work);
}
