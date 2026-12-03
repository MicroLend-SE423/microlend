package pk.edu.giki.microlend.origination;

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
}
