package pk.edu.giki.microlend.origination;

import pk.edu.giki.microlend.common.Money;

/**
 * A customer's recorded loan history, as the eligibility rules and the risk grade need it.
 * The same consistency checks as {@link Applicant} apply when the two are combined.
 *
 * @param existingMonthlyInstalments the regular monthly instalments of the active loans (BR-04)
 * @param activeLoans loans still active (BR-03)
 * @param earlierLoans every loan the customer has held, in any status
 * @param worstDaysPastDue the most days past due recorded on any of them (BR-09)
 * @param priorWriteOff whether any of them was written off (BR-05)
 */
public record BorrowerHistory(Money existingMonthlyInstalments, int activeLoans,
                              int earlierLoans, int worstDaysPastDue, boolean priorWriteOff) {

    /**
     * Returns the history of a first-time borrower.
     *
     * @return no loans, no instalments, no arrears
     */
    public static BorrowerHistory none() {
        return new BorrowerHistory(Money.ZERO, 0, 0, 0, false);
    }
}
