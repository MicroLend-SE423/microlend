package pk.edu.giki.microlend.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.ledger.LoanAccount;
import pk.edu.giki.microlend.ledger.LoanStatus;
import pk.edu.giki.microlend.origination.Borrower;
import pk.edu.giki.microlend.origination.BorrowerHistory;
import pk.edu.giki.microlend.origination.LoanOriginationService;
import pk.edu.giki.microlend.origination.NewLoanRequest;
import pk.edu.giki.microlend.origination.OpenedLoan;
import pk.edu.giki.microlend.origination.OriginationOutcome;
import pk.edu.giki.microlend.origination.RiskGrade;
import pk.edu.giki.microlend.products.Instalment;
import pk.edu.giki.microlend.products.Schedule;

/**
 * Tests for {@link SqliteLoanBook}: opening a loan writes the customer, the loan with its own
 * rate, its instalments and a balanced disbursement pair in one {@code BEGIN IMMEDIATE}
 * transaction, or nothing at all (I-03, contract C-4; FR-08, FR-16; BR-23).
 */
class SqliteLoanBookTest {

    private static final LoanId LOAN = LoanId.of("LN-1");
    private static final LocalDate DISBURSED = LocalDate.of(2027, 1, 31);
    private static final Clock CLOCK =
        Clock.fixed(Instant.parse("2027-01-31T09:00:00Z"), ZoneOffset.UTC);

    @TempDir
    private Path dir;

    private SqliteDatabase database;
    private SqliteLoanBook book;

    private static Money money(final String amount) {
        return Money.of(new BigDecimal(amount));
    }

    private static Schedule schedule() {
        return new Schedule(List.of(
            new Instalment(1, LocalDate.of(2027, 2, 28), money("4000.00"), money("150.00")),
            new Instalment(2, LocalDate.of(2027, 3, 31), money("4000.00"), money("150.00")),
            new Instalment(3, LocalDate.of(2027, 4, 30), money("4000.00"), money("150.00"))));
    }

    private static OpenedLoan loan(final LoanId id, final String customerId) {
        return new OpenedLoan(id, new Borrower(customerId, "Ayesha Khan",
            LocalDate.of(1990, 5, 1), money("50000.00")), "FLAT", money("12000.00"), 1950,
            RiskGrade.B, DISBURSED, schedule());
    }

    private long count(final String sql) throws SQLException {
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getLong(1);
        }
    }

    @BeforeEach
    void seedProduct() throws SQLException {
        database = new SqliteDatabase("jdbc:sqlite:" + dir.resolve("book.db"));
        book = new SqliteLoanBook(database, CLOCK);
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO loan_product (code, product_type,"
                + " annual_rate_bp, min_amount, max_amount, min_tenure_months, max_tenure_months)"
                + " VALUES ('FLAT', 'FLAT_RATE', 1800, 1000000, 50000000, 3, 24)");
        }
    }

    @Test
    @DisplayName("an opened loan is active, keeps its graded rate and has its schedule stored")
    void opensLoanWithSchedule() throws SQLException {
        book.open(loan(LOAN, "C-1"));

        final LoanAccount account = new SqliteLoanRepository(database).findById(LOAN).orElseThrow();
        assertEquals(LoanStatus.ACTIVE, account.status());
        assertEquals(money("12000.00"), account.outstandingPrincipal());
        assertEquals(1950, count("SELECT annual_rate_bp FROM loan WHERE id = 'LN-1'"));
        assertEquals(1, count("SELECT COUNT(*) FROM loan WHERE risk_grade = 'B'"
            + " AND disbursed_on = '2027-01-31' AND customer_id = 'C-1'"));
        assertEquals(schedule().instalments(),
            new SqliteScheduleRepository(database).scheduleFor(LOAN).orElseThrow().instalments());
    }

    @Test
    @DisplayName("disbursement writes a balanced pair: debit PRINCIPAL_DISBURSEMENT, credit payout")
    void disbursementIsBalanced() throws SQLException {
        book.open(loan(LOAN, "C-1"));

        assertEquals(1200000, count("SELECT debit FROM ledger_entry"
            + " WHERE entry_type = 'PRINCIPAL_DISBURSEMENT'"));
        assertEquals(1200000, count("SELECT credit FROM ledger_entry"
            + " WHERE entry_type = 'DISBURSEMENT_PAYOUT'"));
        assertEquals(0, count("SELECT SUM(debit) - SUM(credit) FROM ledger_entry"));
    }

    @Test
    @DisplayName("a second loan for the same customer keeps one customer row")
    void customerIsWrittenOnce() throws SQLException {
        book.open(loan(LOAN, "C-1"));
        book.open(loan(LoanId.of("LN-2"), "C-1"));

        assertEquals(1, count("SELECT COUNT(*) FROM customer"));
        assertEquals(2, count("SELECT COUNT(*) FROM loan WHERE customer_id = 'C-1'"));
        assertEquals(6, count("SELECT COUNT(*) FROM instalment"));
    }

    @Test
    @DisplayName("a failed open writes nothing: no customer, instalments or ledger lines")
    void failedOpenWritesNothing() throws SQLException {
        book.open(loan(LOAN, "C-1"));

        assertThrows(PersistenceException.class, () -> book.open(loan(LOAN, "C-2")));

        assertEquals(0, count("SELECT COUNT(*) FROM customer WHERE id = 'C-2'"));
        assertEquals(3, count("SELECT COUNT(*) FROM instalment"));
        assertEquals(2, count("SELECT COUNT(*) FROM ledger_entry"));
    }

    @Test
    @DisplayName("a loan on an unknown product is refused by the foreign key and writes nothing")
    void unknownProductWritesNothing() throws SQLException {
        final OpenedLoan base = loan(LOAN, "C-1");
        final OpenedLoan unknownProduct = new OpenedLoan(LOAN, base.borrower(), "NO-SUCH",
            base.principal(), base.annualRateBp(), base.grade(), base.disbursedOn(), base.schedule());

        assertThrows(PersistenceException.class, () -> book.open(unknownProduct));

        assertEquals(0, count("SELECT COUNT(*) FROM customer"));
        assertEquals(0, count("SELECT COUNT(*) FROM ledger_entry"));
    }

    @Test
    @DisplayName("DEF-048 (BR-03): two applications at once from a customer who holds one active"
        + " loan open one more loan, not two")
    void concurrentApplicationsKeepTheActiveLoanLimit() throws Exception {
        book.open(loan(LOAN, "C-1"));
        final SqliteBorrowerHistory histories = new SqliteBorrowerHistory(database);
        final CountDownLatch bothRead = new CountDownLatch(2);
        final AtomicInteger ids = new AtomicInteger(1);
        final LoanOriginationService service = new LoanOriginationService(
            new SqliteProductCatalogue(database),
            customerId -> {
                final BorrowerHistory history = histories.historyOf(customerId);
                bothRead.countDown();
                awaitBriefly(bothRead);
                return history;
            },
            book, () -> LoanId.of("LN-" + ids.incrementAndGet()));
        final NewLoanRequest request = new NewLoanRequest(loan(LOAN, "C-1").borrower(), "FLAT",
            money("20000.00"), 12, 0, DISBURSED);

        final ExecutorService pool = Executors.newFixedThreadPool(2);
        final List<OriginationOutcome> outcomes;
        try {
            final Future<OriginationOutcome> first = pool.submit(() -> service.originate(request));
            final Future<OriginationOutcome> second = pool.submit(() -> service.originate(request));
            outcomes = List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }

        assertEquals(1, outcomes.stream().filter(OriginationOutcome::isApproved).count());
        assertEquals(2, count("SELECT COUNT(*) FROM loan WHERE customer_id = 'C-1'"
            + " AND status = 'ACTIVE'"));
    }

    /** Holds the first application after its history read, long enough for a second to race. */
    private static void awaitBriefly(final CountDownLatch latch) {
        try {
            latch.await(1, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
