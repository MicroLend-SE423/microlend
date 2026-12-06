package pk.edu.giki.microlend.origination;

import java.util.function.Supplier;

/**
 * Role interface: records a newly approved loan. Implemented by {@code persistence}, which
 * writes the customer, the loan, its instalments and the disbursement ledger lines together
 * or not at all.
 */
@FunctionalInterface
public interface LoanBook {

    /**
     * Opens the loan.
     *
     * @param loan the approved loan with its schedule
     */
    void open(OpenedLoan loan);

    /**
     * Runs an application's history read and its opening as one unit against other writers,
     * so two applications from one customer cannot both pass the active-loan limit on the same
     * history (BR-03, DEF-048). The default runs the work as it is, for a book with no
     * concurrent writers.
     *
     * @param work the decision and, if approved, the opening
     * @param <T> what the work returns
     * @return the work's result
     */
    default <T> T atomically(final Supplier<T> work) {
        return work.get();
    }
}
