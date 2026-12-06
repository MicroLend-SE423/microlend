package pk.edu.giki.microlend.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.delinquency.Classification;
import pk.edu.giki.microlend.ledger.CoreRepaymentPoster;
import pk.edu.giki.microlend.ledger.EntryType;
import pk.edu.giki.microlend.ledger.InstalmentDue;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.ledger.LedgerReader;
import pk.edu.giki.microlend.ledger.LedgerWriter;
import pk.edu.giki.microlend.ledger.LoanAccount;
import pk.edu.giki.microlend.ledger.LoanRepository;
import pk.edu.giki.microlend.ledger.RepaymentAllocator;
import pk.edu.giki.microlend.ledger.RepaymentCommand;
import pk.edu.giki.microlend.ledger.SettlementPolicy;
import pk.edu.giki.microlend.products.Instalment;

/**
 * Tests for {@link PortfolioReporter} and {@link CsvReportExporter} (BR-36 to BR-39, FR-29,
 * FR-30, FR-32, TC-REP-02 to TC-REP-04).
 */
class PortfolioReporterTest {

    private static final LocalDate AS_AT = LocalDate.of(2027, 4, 10);

    private final List<PortfolioLoan> loans = new ArrayList<>();
    private final Map<LoanId, List<LedgerEntry>> ledger = new HashMap<>();

    private final LedgerReader reader = id -> List.copyOf(ledger.getOrDefault(id, List.of()));
    private final PortfolioReporter reporter =
        new PortfolioReporter(() -> List.copyOf(loans), reader, ZoneOffset.UTC);

    private static Money money(final String amount) {
        return Money.of(new BigDecimal(amount));
    }

    private static Instant noonOn(final LocalDate date) {
        return date.atTime(12, 0).toInstant(ZoneOffset.UTC);
    }

    private void addLoan(final String id, final LocalDate disbursedOn, final String principal,
                         final List<Instalment> schedule) {
        final LoanId loanId = LoanId.of(id);
        loans.add(new PortfolioLoan(loanId, disbursedOn, money(principal), schedule));
        final List<LedgerEntry> entries = ledger.computeIfAbsent(loanId, k -> new ArrayList<>());
        entries.add(LedgerEntry.debit(loanId, EntryType.PRINCIPAL_DISBURSEMENT, money(principal),
            noonOn(disbursedOn)));
        entries.add(LedgerEntry.credit(loanId, EntryType.DISBURSEMENT_PAYOUT, money(principal),
            noonOn(disbursedOn)));
    }

    private void postRepayment(final LoanId loanId, final String principalAmount,
                               final LocalDate dueDate, final String payAmount,
                               final LocalDate payDate) {
        final List<LedgerEntry> entries = ledger.computeIfAbsent(loanId, k -> new ArrayList<>());
        final LedgerWriter writer = new LedgerWriter() {
            @Override
            public void append(final LedgerEntry entry) {
                entries.add(entry);
            }

            @Override
            public void appendAll(final List<LedgerEntry> lines) {
                entries.addAll(lines);
            }
        };
        final LoanAccount[] account = {LoanAccount.active(loanId, money(principalAmount))};
        final LoanRepository repo = new LoanRepository() {
            @Override
            public Optional<LoanAccount> findById(final LoanId id) {
                return id.equals(loanId) ? Optional.of(account[0]) : Optional.empty();
            }

            @Override
            public void save(final LoanAccount updated) {
                account[0] = updated;
            }
        };
        final CoreRepaymentPoster poster = new CoreRepaymentPoster(new RepaymentAllocator(),
            new SettlementPolicy((id, d) -> Money.ZERO), repo,
            (id, d) -> List.of(new InstalmentDue(1, dueDate, Money.ZERO, Money.ZERO,
                Money.ZERO, money(principalAmount))),
            writer, Clock.fixed(noonOn(payDate), ZoneOffset.UTC));
        poster.post(RepaymentCommand.cash(loanId, money(payAmount), payDate));
    }

    @Test
    @DisplayName("TC-REP-02.1 and TC-REP-02.2: PAR30 excludes 30 DPD, includes 31+, and provision coverage matches BR-37")
    void par30AndProvisionCoverage() {
        // Total outstanding 100,000.00: 87,500.00 Standard (0 DPD), 5,000.00 Watch (30 DPD), 7,500.00 Substandard (31 DPD).
        addLoan("LN-STD", LocalDate.of(2027, 3, 10), "87500.00",
            List.of(new Instalment(1, LocalDate.of(2027, 4, 10), money("87500.00"), Money.ZERO)));
        addLoan("LN-30", LocalDate.of(2027, 2, 11), "5000.00",
            List.of(new Instalment(1, AS_AT.minusDays(30), money("5000.00"), Money.ZERO)));
        addLoan("LN-31", LocalDate.of(2027, 2, 10), "7500.00",
            List.of(new Instalment(1, AS_AT.minusDays(31), money("7500.00"), Money.ZERO)));

        final PortfolioReport report = reporter.reportAsAt(AS_AT);

        assertEquals(AS_AT, report.asAt());
        assertEquals(money("100000.00"), report.totalOutstanding());
        assertEquals(money("7500.00"), report.par30Outstanding());
        assertEquals(new BigDecimal("7.50"), report.par30Percent());
        assertEquals(money("3000.00"), report.totalProvision());
        assertEquals(money("12500.00"), report.nonStandardOutstanding());
        assertEquals(new BigDecimal("24.00"), report.provisionCoveragePercent());
    }

    @Test
    @DisplayName("TC-REP-02.3: collection efficiency is amount collected divided by amount due in the period")
    void collectionEfficiency() {
        addLoan("LN-1", LocalDate.of(2027, 3, 1), "10000.00",
            List.of(new Instalment(1, LocalDate.of(2027, 4, 1), money("10000.00"), Money.ZERO)));
        postRepayment(LoanId.of("LN-1"), "10000.00", LocalDate.of(2027, 4, 1),
            "9000.00", LocalDate.of(2027, 4, 5));

        final PortfolioReport report = reporter.reportAsAt(AS_AT);

        assertEquals(money("9000.00"), report.amountCollected());
        assertEquals(money("10000.00"), report.amountDue());
        assertEquals(new BigDecimal("90.00"), report.collectionEfficiencyPercent());
    }

    @Test
    @DisplayName("TC-REP-02.4: zero denominators yield 0.00 rather than arithmetic failure")
    void zeroDenominatorsReturnZero() {
        final PortfolioReport empty = reporter.reportAsAt(AS_AT);
        assertEquals(new BigDecimal("0.00"), empty.par30Percent());
        assertEquals(new BigDecimal("0.00"), empty.provisionCoveragePercent());
        assertEquals(new BigDecimal("0.00"), empty.collectionEfficiencyPercent());

        // Portfolio with one Standard loan not yet due has non-Standard outstanding = 0 and due = 0.
        addLoan("LN-FUTURE", AS_AT, "10000.00",
            List.of(new Instalment(1, AS_AT.plusMonths(1), money("10000.00"), Money.ZERO)));
        final PortfolioReport allStandard = reporter.reportAsAt(AS_AT);
        assertEquals(new BigDecimal("0.00"), allStandard.par30Percent());
        assertEquals(new BigDecimal("0.00"), allStandard.provisionCoveragePercent());
        assertEquals(new BigDecimal("0.00"), allStandard.collectionEfficiencyPercent());
    }

    @Test
    @DisplayName("TC-REP-03.1: report as at a past date is reproduced identically after later postings and loans (BR-39)")
    void reportAsAtPastDateIsReproducible() {
        final LocalDate past = LocalDate.of(2027, 3, 20);
        addLoan("LN-1", LocalDate.of(2027, 2, 1), "10000.00", List.of(
            new Instalment(1, LocalDate.of(2027, 3, 1), money("5000.00"), Money.ZERO),
            new Instalment(2, LocalDate.of(2027, 4, 1), money("5000.00"), Money.ZERO)));
        postRepayment(LoanId.of("LN-1"), "10000.00", LocalDate.of(2027, 3, 1),
            "2000.00", LocalDate.of(2027, 3, 15));

        final PortfolioReport beforeLaterActivity = reporter.reportAsAt(past);

        // Later activity after 'past': pay off the loan and disburse a second loan.
        postRepayment(LoanId.of("LN-1"), "8000.00", LocalDate.of(2027, 3, 1),
            "8000.00", LocalDate.of(2027, 3, 25));
        addLoan("LN-2", LocalDate.of(2027, 3, 26), "20000.00", List.of(
            new Instalment(1, LocalDate.of(2027, 4, 26), money("20000.00"), Money.ZERO)));

        final PortfolioReport reproduced = reporter.reportAsAt(past);

        assertEquals(beforeLaterActivity, reproduced);
    }

    @Test
    @DisplayName("TC-REP-04.1: CsvReportExporter writes header and one row per loan")
    void exportsCsvWithHeaderAndOneRowPerLoan(@TempDir final Path dir) throws IOException {
        addLoan("LN-1", LocalDate.of(2027, 2, 1), "5000.00",
            List.of(new Instalment(1, AS_AT.minusDays(35), money("5000.00"), Money.ZERO)));
        addLoan("LN-2", LocalDate.of(2027, 3, 10), "10000.00",
            List.of(new Instalment(1, AS_AT, money("10000.00"), Money.ZERO)));

        final PortfolioReport report = reporter.reportAsAt(AS_AT);
        final Path csv = dir.resolve("portfolio.csv");
        final ReportExporter exporter = new CsvReportExporter();
        exporter.export(report, csv);

        final List<String> lines = Files.readAllLines(csv);
        assertEquals(3, lines.size());
        assertTrue(lines.get(0).startsWith("loan_id,"), lines.get(0));
        assertTrue(lines.get(1).contains("LN-1"), lines.get(1));
        assertTrue(lines.get(1).contains(Classification.SUBSTANDARD.name()), lines.get(1));
        assertTrue(lines.get(2).contains("LN-2"), lines.get(2));
        assertTrue(lines.get(2).contains(Classification.STANDARD.name()), lines.get(2));
    }

    @Test
    @DisplayName("missing arguments and inverted periods are refused")
    void rejectsInvalidArguments() {
        assertThrows(NullPointerException.class, () -> reporter.reportAsAt(null));
        assertThrows(InvalidStatementRangeException.class,
            () -> reporter.reportAsAt(AS_AT.plusDays(1), AS_AT));
    }

    @Test
    @DisplayName("DEF-054: collection efficiency excludes penalty repayments")
    void collectionEfficiencyExcludesPenaltyRepayments() {
        addLoan("LN-1", LocalDate.of(2027, 3, 1), "10000.00",
            List.of(new Instalment(1, LocalDate.of(2027, 4, 1), money("100.00"), money("20.00"))));
        ledger.put(LoanId.of("LN-1"), List.of(
            LedgerEntry.credit(LoanId.of("LN-1"), EntryType.PRINCIPAL_REPAYMENT,
                money("100.00"), LocalDate.of(2027, 4, 5).atTime(12, 0).toInstant(ZoneOffset.UTC)),
            LedgerEntry.credit(LoanId.of("LN-1"), EntryType.INTEREST_REPAYMENT,
                money("20.00"), LocalDate.of(2027, 4, 5).atTime(12, 0).toInstant(ZoneOffset.UTC)),
            LedgerEntry.credit(LoanId.of("LN-1"), EntryType.PENALTY_REPAYMENT,
                money("50.00"), LocalDate.of(2027, 4, 5).atTime(12, 0).toInstant(ZoneOffset.UTC))));

        final PortfolioReport report = reporter.reportAsAt(AS_AT);

        assertEquals(money("120.00"), report.amountCollected());
        assertEquals(new BigDecimal("100.00"), report.collectionEfficiencyPercent());
    }
}
