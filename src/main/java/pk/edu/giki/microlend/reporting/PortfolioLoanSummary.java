package pk.edu.giki.microlend.reporting;

import java.util.Objects;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.delinquency.Classification;

/**
 * Per-loan figures as at a reporting date, carried in {@link PortfolioReport} and exported
 * by {@link CsvReportExporter} (FR-29, FR-32).
 *
 * @param loanId the loan identifier
 * @param outstandingPrincipal principal still owed as at the report date
 * @param daysPastDue days past due as at the report date
 * @param classification delinquency classification as at the report date
 * @param provision loan-loss provision required as at the report date
 * @param collections scheduled due and collected amounts in the reporting period
 */
public record PortfolioLoanSummary(LoanId loanId, Money outstandingPrincipal, int daysPastDue,
                                   Classification classification, Money provision,
                                   CollectionPeriod collections) {

    /**
     * Scheduled due and collected totals for one loan in the reporting period.
     *
     * @param due scheduled principal and interest due in the period
     * @param collected repayments received in the period
     */
    public record CollectionPeriod(Money due, Money collected) {

        /**
         * Validates the collection totals.
         *
         * @throws NullPointerException if either amount is null
         */
        public CollectionPeriod {
            Objects.requireNonNull(due, "due amount is required");
            Objects.requireNonNull(collected, "collected amount is required");
        }
    }

    /**
     * Validates the loan summary.
     *
     * @throws NullPointerException if any object field is null
     */
    public PortfolioLoanSummary {
        Objects.requireNonNull(loanId, "loan id is required");
        Objects.requireNonNull(outstandingPrincipal, "outstanding principal is required");
        Objects.requireNonNull(classification, "classification is required");
        Objects.requireNonNull(provision, "provision is required");
        Objects.requireNonNull(collections, "collections are required");
    }

    /**
     * Returns the amount due in the reporting period for this loan.
     *
     * @return scheduled amount due
     */
    public Money amountDue() {
        return collections.due();
    }

    /**
     * Returns the amount collected in the reporting period for this loan.
     *
     * @return repayments collected
     */
    public Money amountCollected() {
        return collections.collected();
    }
}
