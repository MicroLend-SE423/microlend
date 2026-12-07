package pk.edu.giki.microlend.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests for schema version 6: an index on {@code ledger_entry (loan_id)}, so reading one
 * loan's ledger is a search, not a scan of every loan's lines (QR-01, DEF-051). End of day
 * reads each loan's ledger, and the table grows by two penalty lines per loan per day, so
 * without the index each run is slower than the last.
 */
class SchemaVersion6Test {

    /** The query {@code SqliteLedgerRepository.entriesFor} runs, with a literal loan id. */
    private static final String ONE_LOANS_LEDGER = "SELECT id, loan_id, entry_type, debit,"
        + " credit, posted_at, reverses_entry_id, reason FROM ledger_entry"
        + " WHERE loan_id = 'LN-1' ORDER BY id";

    private static final String SEED_LOAN =
        "INSERT INTO customer (id, full_name, date_of_birth, monthly_income)"
            + " VALUES ('C-1', 'Test Borrower', '1990-01-15', 6000000);"
            + "INSERT INTO loan_product (code, product_type, annual_rate_bp, min_amount,"
            + " max_amount, min_tenure_months, max_tenure_months)"
            + " VALUES ('FLAT', 'FLAT_RATE', 2400, 1000000, 50000000, 3, 24);"
            + "INSERT INTO loan (id, customer_id, product_code, principal, outstanding, status,"
            + " risk_grade, disbursed_on) VALUES ('LN-1', 'C-1', 'FLAT', 1000000, 1000000,"
            + " 'ACTIVE', 'A', '2026-10-01');"
            + "INSERT INTO ledger_entry (loan_id, entry_type, debit, credit, posted_at)"
            + " VALUES ('LN-1', 'PENALTY_ACCRUAL', 500, 0, '2027-09-30T18:00:00Z');"
            + "INSERT INTO ledger_entry (loan_id, entry_type, debit, credit, posted_at)"
            + " VALUES ('LN-1', 'PENALTY_INCOME', 0, 500, '2027-09-30T18:00:00Z')";

    @TempDir
    private Path dir;

    private static void exec(final Connection connection, final String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            for (final String part : sql.split(";")) {
                statement.executeUpdate(part);
            }
        }
    }

    private static long queryLong(final Connection connection, final String sql)
        throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getLong(1);
        }
    }

    /** SQLite's plan for a query: one line per step, the detail column of each. */
    private static String plan(final Connection connection, final String sql)
        throws SQLException {
        final StringBuilder plan = new StringBuilder();
        try (Statement statement = connection.createStatement();
             ResultSet steps = statement.executeQuery("EXPLAIN QUERY PLAN " + sql)) {
            while (steps.next()) {
                plan.append(steps.getString("detail")).append('\n');
            }
        }
        return plan.toString();
    }

    @Test
    @DisplayName("a new database reads one loan's ledger through the loan_id index")
    void newDatabaseSearchesByLoan() throws SQLException {
        final SqliteDatabase database = new SqliteDatabase("jdbc:sqlite:" + dir.resolve("new.db"));
        try (Connection connection = database.connect()) {
            assertEquals(6, queryLong(connection, "PRAGMA user_version"));
            final String plan = plan(connection, ONE_LOANS_LEDGER);
            assertTrue(plan.contains("USING INDEX ledger_entry_loan"), plan);
            assertTrue(!plan.contains("TEMP B-TREE"), "no sort step for ORDER BY id: " + plan);
        }
    }

    @Test
    @DisplayName("a version 5 database keeps its rows and gains the index")
    void upgradesVersion5InPlace() throws SQLException {
        final String url = "jdbc:sqlite:" + dir.resolve("old.db");
        try (Connection raw = DriverManager.getConnection(url)) {
            exec(raw, "PRAGMA foreign_keys = ON");
            exec(raw, String.join(";", SchemaMigrator.VERSION_1));
            exec(raw, String.join(";", SchemaMigrator.VERSION_2));
            exec(raw, String.join(";", SchemaMigrator.VERSION_3));
            exec(raw, String.join(";", SchemaMigrator.VERSION_4));
            exec(raw, String.join(";", SchemaMigrator.VERSION_5));
            exec(raw, "PRAGMA user_version = 5");
            exec(raw, SEED_LOAN);
            assertTrue(plan(raw, ONE_LOANS_LEDGER).contains("SCAN ledger_entry"),
                "version 5 scans the whole table");
        }

        try (Connection connection = new SqliteDatabase(url).connect()) {
            assertEquals(6, queryLong(connection, "PRAGMA user_version"));
            assertEquals(2, queryLong(connection, "SELECT COUNT(*) FROM ledger_entry"));
            assertTrue(plan(connection, ONE_LOANS_LEDGER).contains("USING INDEX ledger_entry_loan"));
        }
    }
}
