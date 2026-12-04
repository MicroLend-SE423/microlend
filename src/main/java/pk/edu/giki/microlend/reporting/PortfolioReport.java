package pk.edu.giki.microlend.reporting;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import pk.edu.giki.microlend.common.Money;

/**
 * Immutable portfolio risk and collection report as at a stated business date
 * (BR-36 to BR-39, FR-29, FR-30).
 *
 * @param asAt the reporting business date
 * @param totals the underlying monetary totals across the portfolio
 * @param ratios the computed percentage ratios (scale 2, HALF_EVEN)
 * @param loans per-loan breakdown included in the report
 */
public record PortfolioReport(LocalDate asAt, PortfolioTotals totals, PortfolioRatios ratios,
                              List<PortfolioLoanSummary> loans) {

    /**
     * Underlying portfolio monetary totals (BR-36 to BR-38).
     *
     * @param totalOutstanding total outstanding principal across the portfolio
     * @param par30Outstanding outstanding principal of loans 31+ days past due
     * @param totalProvision total provision held across outstanding loans
     * @param nonStandardOutstanding outstanding principal of non-Standard loans
     * @param amountCollected amount collected in the reporting period
     * @param amountDue amount due in the reporting period
     */
    public record PortfolioTotals(Money totalOutstanding, Money par30Outstanding,
                                  Money totalProvision, Money nonStandardOutstanding,
                                  Money amountCollected, Money amountDue) {

        /**
         * Validates the portfolio totals.
         *
         * @throws NullPointerException if any total is null
         */
        public PortfolioTotals {
            Objects.requireNonNull(totalOutstanding, "total outstanding is required");
            Objects.requireNonNull(par30Outstanding, "PAR30 outstanding is required");
            Objects.requireNonNull(totalProvision, "total provision is required");
            Objects.requireNonNull(nonStandardOutstanding, "non-Standard outstanding is required");
            Objects.requireNonNull(amountCollected, "amount collected is required");
            Objects.requireNonNull(amountDue, "amount due is required");
        }
    }

    /**
     * Portfolio risk and collection efficiency ratios in percent (BR-36 to BR-38).
     *
     * @param par30Percent PAR30 percentage (0.00 when total outstanding is zero)
     * @param provisionCoveragePercent provision coverage percentage (0.00 when non-Standard is zero)
     * @param collectionEfficiencyPercent collection efficiency percentage (0.00 when due is zero)
     */
    public record PortfolioRatios(BigDecimal par30Percent, BigDecimal provisionCoveragePercent,
                                  BigDecimal collectionEfficiencyPercent) {

        /**
         * Validates the ratios.
         *
         * @throws NullPointerException if any ratio is null
         */
        public PortfolioRatios {
            Objects.requireNonNull(par30Percent, "PAR30 percent is required");
            Objects.requireNonNull(provisionCoveragePercent, "provision coverage percent is required");
            Objects.requireNonNull(collectionEfficiencyPercent,
                "collection efficiency percent is required");
        }
    }

    /**
     * Validates and copies the report.
     *
     * @throws NullPointerException if any argument or loan element is null
     */
    public PortfolioReport {
        Objects.requireNonNull(asAt, "report date is required");
        Objects.requireNonNull(totals, "totals are required");
        Objects.requireNonNull(ratios, "ratios are required");
        loans = List.copyOf(Objects.requireNonNull(loans, "loans are required"));
    }

    /** Returns total outstanding principal as at {@link #asAt()}. */
    public Money totalOutstanding() {
        return totals.totalOutstanding();
    }

    /** Returns outstanding principal of loans 31+ days past due (BR-36). */
    public Money par30Outstanding() {
        return totals.par30Outstanding();
    }

    /** Returns PAR30 percentage (BR-36). */
    public BigDecimal par30Percent() {
        return ratios.par30Percent();
    }

    /** Returns total loan-loss provision held (BR-37). */
    public Money totalProvision() {
        return totals.totalProvision();
    }

    /** Returns outstanding principal of non-Standard loans (BR-37). */
    public Money nonStandardOutstanding() {
        return totals.nonStandardOutstanding();
    }

    /** Returns provision coverage percentage (BR-37). */
    public BigDecimal provisionCoveragePercent() {
        return ratios.provisionCoveragePercent();
    }

    /** Returns total amount collected in the reporting period (BR-38). */
    public Money amountCollected() {
        return totals.amountCollected();
    }

    /** Returns total amount due in the reporting period (BR-38). */
    public Money amountDue() {
        return totals.amountDue();
    }

    /** Returns collection efficiency percentage (BR-38). */
    public BigDecimal collectionEfficiencyPercent() {
        return ratios.collectionEfficiencyPercent();
    }
}
