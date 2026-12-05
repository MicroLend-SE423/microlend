package pk.edu.giki.microlend.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.ledger.CoreRepaymentPoster;
import pk.edu.giki.microlend.ledger.InstalmentDue;
import pk.edu.giki.microlend.ledger.InstalmentsDueSource;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.ledger.RepaymentAllocator;
import pk.edu.giki.microlend.ledger.RepaymentCommand;
import pk.edu.giki.microlend.ledger.RepaymentPoster;
import pk.edu.giki.microlend.ledger.SettlementPolicy;
import pk.edu.giki.microlend.ledger.TransactionalPoster;

/**
 * DEF-022 and DEF-011 (CAPA-004, M1 section 3.6): two posters on separate database
 * handles stand for two processes, for example a statement import run while the web
 * server is up. Neither shares the other's in-process lock, so only the database can
 * keep them apart: each posting must read the loan, allocate and save it inside one
 * {@code BEGIN IMMEDIATE} transaction.
 */
class TwoProcessPostingTest {

    private static final LoanId LOAN = LoanId.of("LN-1");
    private static final LocalDate TODAY = LocalDate.of(2027, 3, 11);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-03-11T10:00:00Z"),
        ZoneOffset.UTC);
    private static final List<InstalmentDue> OWING = List.of(new InstalmentDue(1,
        LocalDate.of(2027, 3, 1), Money.ZERO, Money.ZERO, Money.ZERO, money("1000.00")));

    @TempDir
    private Path dir;

    private static Money money(final String amount) {
        return Money.of(new BigDecimal(amount));
    }

    private static RepaymentPoster posterOn(final SqliteDatabase database,
                                            final InstalmentsDueSource owing) {
        return new TransactionalPoster(new CoreRepaymentPoster(new RepaymentAllocator(),
            new SettlementPolicy((loan, date) -> Money.ZERO),
            new SqliteLoanRepository(database), owing, new SqliteLedgerRepository(database),
            CLOCK), new SqlitePostingTransaction(database));
    }

    private static long queryLong(final Connection connection, final String sql)
        throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getLong(1);
        }
    }

    @Test
    @DisplayName("a posting that reads the loan while another process posts to it loses no update")
    void concurrentPostingsFromTwoProcessesLoseNothing() throws Exception {
        final String url = "jdbc:sqlite:" + dir.resolve("two-process.db");
        final SqliteDatabase first = new SqliteDatabase(url);
        try (Connection connection = first.connect(); Statement seed = connection.createStatement()) {
            seed.executeUpdate("INSERT INTO customer (id, full_name, date_of_birth, monthly_income)"
                + " VALUES ('C-1', 'Test Borrower', '1990-01-15', 6000000)");
            seed.executeUpdate("INSERT INTO loan_product (code, product_type, annual_rate_bp,"
                + " min_amount, max_amount, min_tenure_months, max_tenure_months)"
                + " VALUES ('FLAT', 'FLAT_RATE', 2400, 1000000, 50000000, 3, 24)");
            seed.executeUpdate("INSERT INTO loan (id, customer_id, product_code, principal,"
                + " outstanding, status, risk_grade, disbursed_on) VALUES ('LN-1', 'C-1', 'FLAT',"
                + " 100000, 100000, 'ACTIVE', 'A', '2027-01-01')");
        }
        final SqliteDatabase second = new SqliteDatabase(url);

        // Posting A has read the loan and pauses before saving; posting B runs meanwhile.
        final CountDownLatch aHasRead = new CountDownLatch(1);
        final CountDownLatch bFinished = new CountDownLatch(1);
        final RepaymentPoster slow = posterOn(first, (loan, date) -> {
            aHasRead.countDown();
            try {
                // Without a transaction B finishes inside this wait and A then saves a stale
                // balance. With one, B waits on A's write lock, so this wait just runs out.
                bFinished.await(500, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return OWING;
        });
        final RepaymentPoster other = posterOn(second, (loan, date) -> OWING);

        final ExecutorService processA = Executors.newSingleThreadExecutor();
        try {
            final Future<?> a = processA.submit(
                () -> slow.post(RepaymentCommand.cash(LOAN, money("100.00"), TODAY)));
            assertTrue(aHasRead.await(10, TimeUnit.SECONDS), "posting A never read the loan");
            other.post(RepaymentCommand.cash(LOAN, money("100.00"), TODAY));
            bFinished.countDown();
            a.get(20, TimeUnit.SECONDS);
        } finally {
            processA.shutdownNow();
        }

        try (Connection connection = first.connect()) {
            assertEquals(80000, queryLong(connection,
                "SELECT outstanding FROM loan WHERE id = 'LN-1'"),
                "both principal payments of 100.00 must reduce the outstanding 1000.00");
            assertEquals(0, queryLong(connection,
                "SELECT SUM(debit) - SUM(credit) FROM ledger_entry"));
        }
        final List<LedgerEntry> lines = new SqliteLedgerRepository(first).entriesFor(LOAN);
        assertEquals(4, lines.size(), "two postings of a receipt and a principal line each");
    }
}
