package pk.edu.giki.microlend;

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
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.delinquency.EndOfDayEngine;
import pk.edu.giki.microlend.delinquency.EodReport;
import pk.edu.giki.microlend.ledger.InstalmentDue;
import pk.edu.giki.microlend.persistence.SqliteDatabase;

/**
 * Failures injected into a concurrent end-of-day run on SQLite, through the production store
 * and the four-thread engine (M3 concurrency criterion; M1 section 3.6; FR-26, QR-03).
 *
 * <p>Two faults: one loan's write fails half-way through its transaction, and another
 * process holds the database's write lock for longer than the busy timeout. In both, the
 * affected loans are reported and nothing of theirs is half-written, the other loans finish,
 * the ledger stays balanced, and a re-run completes the work without accruing twice.</p>
 */
class EndOfDayFaultInjectionTest {

    private static final int LOANS = 6;
    private static final LocalDate TODAY = LocalDate.of(2027, 3, 11);
    private static final Clock CLOCK =
        Clock.fixed(Instant.parse("2027-03-11T18:00:00Z"), ZoneOffset.UTC);
    private static final String BALANCE = "SELECT SUM(debit) - SUM(credit) FROM ledger_entry";

    @TempDir
    private Path dir;

    private SqliteDatabase database;
    private EndOfDayEngine engine;

    @BeforeEach
    void seed() throws SQLException {
        database = new SqliteDatabase("jdbc:sqlite:" + dir.resolve("faults.db"));
        exec("INSERT INTO customer (id, full_name, date_of_birth, monthly_income)"
            + " VALUES ('C-1', 'Test Borrower', '1990-01-15', 6000000)");
        exec("INSERT INTO loan_product (code, product_type, annual_rate_bp, min_amount,"
            + " max_amount, min_tenure_months, max_tenure_months)"
            + " VALUES ('FLAT', 'FLAT_RATE', 2400, 1000000, 50000000, 3, 24)");
        for (int i = 1; i <= LOANS; i++) {
            exec("INSERT INTO loan (id, customer_id, product_code, principal, outstanding,"
                + " status, risk_grade, disbursed_on) VALUES ('LN-" + i + "', 'C-1', 'FLAT',"
                + " 5000000, 5000000, 'ACTIVE', 'A', '2026-10-01')");
        }
        final List<InstalmentDue> overdue = List.of(new InstalmentDue(1, TODAY.minusDays(10),
            Money.ZERO, Money.ZERO, Money.ZERO, Money.of(new BigDecimal("40000.00"))));
        engine = new CompositionRoot(database, CLOCK, (loan, date) -> overdue,
            (loan, date) -> Money.ZERO, () -> "teller.amina").endOfDayEngine();
    }

    private void exec(final String sql) throws SQLException {
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private long query(final String sql) throws SQLException {
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getLong(1);
        }
    }

    @Test
    @DisplayName("a write that fails half-way rolls back that loan alone; a re-run completes it")
    void failedWriteRollsBackOneLoan() throws SQLException {
        exec("CREATE TRIGGER inject_failure BEFORE INSERT ON ledger_entry"
            + " WHEN NEW.loan_id = 'LN-3' AND NEW.entry_type = 'PENALTY_INCOME'"
            + " BEGIN SELECT RAISE(ABORT, 'injected failure'); END");

        final EodReport failed = engine.run(TODAY);

        assertEquals(Set.of(LoanId.of("LN-3")), failed.failures().keySet());
        assertEquals(LOANS - 1, failed.recorded());
        assertEquals(0, query("SELECT COUNT(*) FROM delinquency_snapshot WHERE loan_id = 'LN-3'"));
        assertEquals(0, query("SELECT COUNT(*) FROM ledger_entry WHERE loan_id = 'LN-3'"));
        assertEquals(0, query(BALANCE));

        exec("DROP TRIGGER inject_failure");
        final EodReport rerun = engine.run(TODAY);

        assertTrue(rerun.failures().isEmpty());
        assertEquals(1, rerun.recorded());
        assertEquals(LOANS - 1, rerun.alreadyRecorded());
        assertEquals(2L * LOANS, query("SELECT COUNT(*) FROM ledger_entry"));
        assertEquals(0, query(BALANCE));
    }

    @Test
    @DisplayName("a write lock held past the busy timeout fails every loan cleanly; re-runs recover")
    void lockedDatabaseIsReportedAndRecovered() throws SQLException {
        final EodReport blocked;
        try (Connection otherProcess = database.connect();
             Statement hold = otherProcess.createStatement()) {
            hold.execute("BEGIN IMMEDIATE");
            blocked = engine.run(TODAY);
            hold.execute("ROLLBACK");
        }

        assertEquals(LOANS, blocked.failures().size());
        assertEquals(0, blocked.recorded());
        assertEquals(0, query("SELECT COUNT(*) FROM delinquency_snapshot"));
        assertEquals(0, query("SELECT COUNT(*) FROM ledger_entry"));

        final EodReport recovered = engine.run(TODAY);
        final EodReport repeated = engine.run(TODAY);

        assertTrue(recovered.failures().isEmpty());
        assertEquals(LOANS, recovered.recorded());
        assertEquals(0, repeated.recorded());
        assertEquals(LOANS, repeated.alreadyRecorded());
        assertEquals(2L * LOANS, query("SELECT COUNT(*) FROM ledger_entry"));
        assertEquals(0, query(BALANCE));
    }
}
