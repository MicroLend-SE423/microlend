package pk.edu.giki.microlend.reporting;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.delinquency.Classification;
import pk.edu.giki.microlend.delinquency.DaysPastDueCalculator;
import pk.edu.giki.microlend.delinquency.DelinquencyClassifier;
import pk.edu.giki.microlend.delinquency.ProvisioningPolicy;
import pk.edu.giki.microlend.ledger.EntryType;
import pk.edu.giki.microlend.ledger.InstalmentDue;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.ledger.LedgerReader;
import pk.edu.giki.microlend.products.Instalment;

/**
 * Produces portfolio risk and collection efficiency reports as at any business date
 * (BR-36 to BR-39, FR-29, FR-30, TC-REP-02, TC-REP-03).
 *
 * <p>Reads only through {@link PortfolioReader} and {@link LedgerReader}; never modifies
 * state. Every figure is reconstructed from disbursements, schedules and ledger entries posted on
 * or before {@code asAt}, so running a report for a past date reproduces the exact same figures
 * even after later repayments or new loans (BR-39).</p>
 *
 * <p><b>Zero denominators (TC-REP-02.4):</b> when a ratio's denominator is zero (empty
 * portfolio, no non-Standard loans, or nothing due in the period), the ratio is reported as
 * {@code 0.00%}.</p>
 */
public final class PortfolioReporter {

    private static final int PAR30_MIN_DAYS = 31;
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal ZERO_PERCENT = BigDecimal.ZERO.setScale(Money.SCALE);
    private static final Set<EntryType> REPAYMENT_TYPES = EnumSet.of(
        EntryType.PENALTY_REPAYMENT,
        EntryType.FEE_REPAYMENT,
        EntryType.INTEREST_REPAYMENT,
        EntryType.PRINCIPAL_REPAYMENT,
        EntryType.ADVANCE_CREDIT);

    private final PortfolioReader portfolio;
    private final LedgerReader ledger;
    private final ZoneId zone;
    private final DaysPastDueCalculator dpdCalculator = new DaysPastDueCalculator();
    private final DelinquencyClassifier classifier = new DelinquencyClassifier();
    private final ProvisioningPolicy provisioning = new ProvisioningPolicy();

    /**
     * Creates a portfolio reporter.
     *
     * @param portfolio read-only source of loans and schedules
     * @param ledger read-only view of the ledger
     * @param zone time zone converting posting instants into business days
     * @throws NullPointerException if any argument is null
     */
    public PortfolioReporter(final PortfolioReader portfolio, final LedgerReader ledger,
                             final ZoneId zone) {
        this.portfolio = Objects.requireNonNull(portfolio, "portfolio reader is required");
        this.ledger = Objects.requireNonNull(ledger, "ledger reader is required");
        this.zone = Objects.requireNonNull(zone, "time zone is required");
    }

    /**
     * Produces the portfolio report as at {@code asAt}, measuring collection efficiency across
     * all instalments due and repayments received up to {@code asAt}.
     *
     * @param asAt the reporting business date
     * @return the immutable portfolio report
     * @throws NullPointerException if {@code asAt} is null
     */
    public PortfolioReport reportAsAt(final LocalDate asAt) {
        Objects.requireNonNull(asAt, "report date is required");
        return reportAsAt(LocalDate.MIN, asAt);
    }

    /**
     * Produces the portfolio report as at {@code asAt}, measuring collection efficiency over the
     * inclusive period {@code [periodFrom, asAt]}.
     *
     * @param periodFrom start of the collection efficiency period, inclusive
     * @param asAt end of the period and the reporting business date, inclusive
     * @return the immutable portfolio report
     * @throws NullPointerException if either date is null
     * @throws InvalidStatementRangeException if {@code periodFrom} is after {@code asAt}
     */
    public PortfolioReport reportAsAt(final LocalDate periodFrom, final LocalDate asAt) {
        Objects.requireNonNull(periodFrom, "period start date is required");
        Objects.requireNonNull(asAt, "report date is required");
        if (periodFrom.isAfter(asAt)) {
            throw new InvalidStatementRangeException(periodFrom, asAt);
        }

        Money totalOutstanding = Money.ZERO;
        Money par30Outstanding = Money.ZERO;
        Money totalProvision = Money.ZERO;
        Money nonStandardOutstanding = Money.ZERO;
        Money totalCollected = Money.ZERO;
        Money totalDue = Money.ZERO;
        final List<PortfolioLoanSummary> summaries = new ArrayList<>();

        for (final PortfolioLoan loan : portfolio.allLoans()) {
            if (loan.disbursedOn().isAfter(asAt)) {
                continue;
            }
            final PortfolioLoanSummary summary = summariseLoan(loan, periodFrom, asAt);
            summaries.add(summary);
            totalOutstanding = totalOutstanding.plus(summary.outstandingPrincipal());
            if (summary.daysPastDue() >= PAR30_MIN_DAYS) {
                par30Outstanding = par30Outstanding.plus(summary.outstandingPrincipal());
            }
            totalProvision = totalProvision.plus(summary.provision());
            if (summary.classification() != Classification.STANDARD) {
                nonStandardOutstanding = nonStandardOutstanding.plus(summary.outstandingPrincipal());
            }
            totalCollected = totalCollected.plus(summary.amountCollected());
            totalDue = totalDue.plus(summary.amountDue());
        }

        final PortfolioReport.PortfolioTotals totals = new PortfolioReport.PortfolioTotals(
            totalOutstanding, par30Outstanding, totalProvision, nonStandardOutstanding,
            totalCollected, totalDue);
        final PortfolioReport.PortfolioRatios ratios = new PortfolioReport.PortfolioRatios(
            percent(par30Outstanding, totalOutstanding),
            percent(totalProvision, nonStandardOutstanding),
            percent(totalCollected, totalDue));
        return new PortfolioReport(asAt, totals, ratios, summaries);
    }

    private PortfolioLoanSummary summariseLoan(final PortfolioLoan loan,
                                               final LocalDate periodFrom, final LocalDate asAt) {
        final List<LedgerEntry> entriesAsAt = entriesUpTo(loan, asAt);
        final Money principalPaid = netMovement(entriesAsAt, EntryType.PRINCIPAL_REPAYMENT);
        final Money writtenOff = netMovement(entriesAsAt, EntryType.PRINCIPAL_WRITTEN_OFF);
        final Money principalReduced = principalPaid.plus(writtenOff);
        final Money outstanding = loan.principal().isGreaterThan(principalReduced)
            ? loan.principal().minus(principalReduced) : Money.ZERO;

        final int dpd = outstanding.isZero() ? 0 : daysPastDue(loan, entriesAsAt, asAt);
        final Classification classification = classifier.classify(dpd);
        final Money provision = outstanding.isZero()
            ? Money.ZERO : provisioning.provisionFor(classification, outstanding);

        final Money due = scheduledDueInPeriod(loan.instalments(), periodFrom, asAt);
        final Money collected = collectedInPeriod(entriesAsAt, periodFrom, asAt);
        return new PortfolioLoanSummary(loan.loanId(), outstanding, dpd, classification,
            provision, new PortfolioLoanSummary.CollectionPeriod(due, collected));
    }

    private int daysPastDue(final PortfolioLoan loan, final List<LedgerEntry> entriesAsAt,
                            final LocalDate asAt) {
        Money interestPaid = netMovement(entriesAsAt, EntryType.INTEREST_REPAYMENT);
        Money principalPaid = netMovement(entriesAsAt, EntryType.PRINCIPAL_REPAYMENT);
        final List<InstalmentDue> unpaidDue = new ArrayList<>();
        for (final Instalment instalment : loan.instalments()) {
            final Money interestCover = min(interestPaid, instalment.interest());
            interestPaid = interestPaid.minus(interestCover);
            final Money interestOwed = instalment.interest().minus(interestCover);

            final Money principalCover = min(principalPaid, instalment.principal());
            principalPaid = principalPaid.minus(principalCover);
            final Money principalOwed = instalment.principal().minus(principalCover);

            if (!instalment.dueDate().isAfter(asAt)
                    && (!interestOwed.isZero() || !principalOwed.isZero())) {
                unpaidDue.add(new InstalmentDue(instalment.sequence(), instalment.dueDate(),
                    Money.ZERO, Money.ZERO, interestOwed, principalOwed));
            }
        }
        return dpdCalculator.daysPastDue(unpaidDue, asAt);
    }

    private List<LedgerEntry> entriesUpTo(final PortfolioLoan loan, final LocalDate asAt) {
        final List<LedgerEntry> entries = new ArrayList<>();
        for (final LedgerEntry entry : ledger.entriesFor(loan.loanId())) {
            if (!dayOf(entry).isAfter(asAt)) {
                entries.add(entry);
            }
        }
        return entries;
    }

    private LocalDate dayOf(final LedgerEntry entry) {
        return entry.postedAt().atZone(zone).toLocalDate();
    }

    private static Money netMovement(final List<LedgerEntry> entries, final EntryType target) {
        Money added = Money.ZERO;
        Money reversed = Money.ZERO;
        for (final LedgerEntry entry : entries) {
            final boolean isReversal = entry.isReversal();
            final EntryType effective = isReversal
                ? entry.reverses().map(LedgerEntry::type).orElse(EntryType.REVERSAL)
                : entry.type();
            if (effective == target) {
                if (isReversal) {
                    reversed = reversed.plus(entry.amount());
                } else {
                    added = added.plus(entry.amount());
                }
            }
        }
        return added.isGreaterThan(reversed) ? added.minus(reversed) : Money.ZERO;
    }

    private static Money scheduledDueInPeriod(final List<Instalment> instalments,
                                              final LocalDate periodFrom, final LocalDate asAt) {
        Money due = Money.ZERO;
        for (final Instalment instalment : instalments) {
            final LocalDate date = instalment.dueDate();
            if (!date.isBefore(periodFrom) && !date.isAfter(asAt)) {
                due = due.plus(instalment.total());
            }
        }
        return due;
    }

    private Money collectedInPeriod(final List<LedgerEntry> entriesAsAt,
                                    final LocalDate periodFrom, final LocalDate asAt) {
        Money collected = Money.ZERO;
        Money reversed = Money.ZERO;
        for (final LedgerEntry entry : entriesAsAt) {
            final LocalDate day = dayOf(entry);
            if (day.isBefore(periodFrom) || day.isAfter(asAt)) {
                continue;
            }
            final boolean isReversal = entry.isReversal();
            final EntryType effective = isReversal
                ? entry.reverses().map(LedgerEntry::type).orElse(EntryType.REVERSAL)
                : entry.type();
            if (REPAYMENT_TYPES.contains(effective)) {
                if (isReversal) {
                    reversed = reversed.plus(entry.amount());
                } else {
                    collected = collected.plus(entry.amount());
                }
            }
        }
        return collected.isGreaterThan(reversed) ? collected.minus(reversed) : Money.ZERO;
    }

    private static BigDecimal percent(final Money numerator, final Money denominator) {
        if (denominator.isZero()) {
            return ZERO_PERCENT;
        }
        return new BigDecimal(numerator.toPlainString())
            .multiply(HUNDRED)
            .divide(new BigDecimal(denominator.toPlainString()), MathContext.DECIMAL128)
            .setScale(Money.SCALE, Money.ROUNDING);
    }

    private static Money min(final Money available, final Money required) {
        return available.isGreaterThan(required) ? required : available;
    }
}
