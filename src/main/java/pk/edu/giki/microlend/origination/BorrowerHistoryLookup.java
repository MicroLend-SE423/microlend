package pk.edu.giki.microlend.origination;

/**
 * Role interface: reads a customer's loan history. Declared here, where it is used, and
 * implemented by {@code persistence} (dependency inversion, M1 design section 4.5).
 */
@FunctionalInterface
public interface BorrowerHistoryLookup {

    /**
     * Returns the customer's recorded loan history.
     *
     * @param customerId the customer
     * @return the history; {@link BorrowerHistory#none()} for a customer with no loans
     */
    BorrowerHistory historyOf(String customerId);
}
