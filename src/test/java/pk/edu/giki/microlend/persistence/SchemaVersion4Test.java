package pk.edu.giki.microlend.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.ledger.EntryType;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.ledger.LoanAccount;
import pk.edu.giki.microlend.ledger.WriteOffPosting;

/**
 * Tests for schema version 4: {@code PRINCIPAL_WRITTEN_OFF} is the credit leg that
 * balances {@code WRITE_OFF} (BR-23, BR-32, contract C-2). Earlier versions are never
 * edited; existing databases are upgraded in place.
 */
class SchemaVersion4Test {

    private static final String SEED_LOAN =
        "INSERT INTO customer (id, full_name, date_of_birth, monthly_income)"
            + " VALUES ('C-1', 'Test Borrower', '1990-01-15', 6000000);"
            + "INSERT INTO loan_product (code, product_type, annual_rate_bp, min_amount,"
            + " max_amount, min_tenure_months, max_tenure_months)"
            + " VALUES ('FLAT', 'FLAT_RATE', 2400, 1000000, 50000000, 3, 24);"
            + "INSERT INTO loan (id, customer_id, product_code, principal, outstanding, status,"
            + " risk_grade, disbursed_on) VALUES ('LN-1', 'C-1', 'FLAT', 1000000, 1000000,"
            + " 'ACTIVE', 'A', '2026-10-01')";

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

    private static String insertEntry(final String type, final int debit, final int credit) {
        return "INSERT INTO ledger_entry (loan_id, entry_type, debit, credit, posted_at)"
            + " VALUES ('LN-1', '" + type + "', " + debit + ", " + credit
            + ", '2027-09-30T18:00:00Z')";
    }

    @Test
    @DisplayName("a written-off loan's balanced pair round-trips through the SQLite ledger")
    void writeOffPairIsStored() throws SQLException {
        final SqliteDatabase database = new SqliteDatabase("jdbc:sqlite:" + dir.resolve("new.db"));
        try (Connection connection = database.connect()) {
            assertEquals(SchemaMigrator.CURRENT_VERSION, queryLong(connection, "PRAGMA user_version"));
            exec(connection, SEED_LOAN);
        }
        final LoanId loan = LoanId.of("LN-1");
        final List<LedgerEntry> pair = WriteOffPosting.linesFor(
            LoanAccount.active(loan, Money.of(new BigDecimal("10000.00")))
                .writeOff(LocalDate.of(2027, 9, 30)),
            Instant.parse("2027-09-30T18:00:00Z"));
        final SqliteLedgerRepository ledger = new SqliteLedgerRepository(database);

        ledger.appendAll(pair);

        final List<LedgerEntry> stored = ledger.entriesFor(loan);
        assertEquals(List.of(EntryType.WRITE_OFF, EntryType.PRINCIPAL_WRITTEN_OFF),
            stored.stream().map(LedgerEntry::type).toList());
        try (Connection connection = database.connect()) {
            assertEquals(0, queryLong(connection,
                "SELECT SUM(debit) - SUM(credit) FROM ledger_entry"));
        }
    }

    @Test
    @DisplayName("a version 3 database keeps its rows and then accepts the new credit leg")
    void upgradesVersion3InPlace() throws SQLException {
        final String url = "jdbc:sqlite:" + dir.resolve("old.db");
        try (Connection raw = DriverManager.getConnection(url)) {
            exec(raw, "PRAGMA foreign_keys = ON");
            exec(raw, String.join(";", SchemaMigrator.VERSION_1));
            exec(raw, String.join(";", SchemaMigrator.VERSION_2));
            exec(raw, String.join(";", SchemaMigrator.VERSION_3));
            exec(raw, "PRAGMA user_version = 3");
            exec(raw, SEED_LOAN);
            exec(raw, insertEntry("PRINCIPAL_DISBURSEMENT", 1000000, 0));
            exec(raw, insertEntry("DISBURSEMENT_PAYOUT", 0, 1000000));
            assertThrows(SQLException.class,
                () -> exec(raw, insertEntry("PRINCIPAL_WRITTEN_OFF", 0, 5)));
        }

        try (Connection connection = new SqliteDatabase(url).connect()) {
            assertEquals(SchemaMigrator.CURRENT_VERSION, queryLong(connection, "PRAGMA user_version"));
            assertEquals(2, queryLong(connection, "SELECT COUNT(*) FROM ledger_entry"));
            exec(connection, insertEntry("WRITE_OFF", 5, 0));
            exec(connection, insertEntry("PRINCIPAL_WRITTEN_OFF", 0, 5));
            assertEquals(0, queryLong(connection,
                "SELECT SUM(debit) - SUM(credit) FROM ledger_entry"));
            try (Statement statement = connection.createStatement();
                 ResultSet violations = statement.executeQuery("PRAGMA foreign_key_check")) {
                assertFalse(violations.next());
            }
        }
    }
}
