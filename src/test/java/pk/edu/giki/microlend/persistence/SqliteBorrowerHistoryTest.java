package pk.edu.giki.microlend.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.origination.BorrowerHistory;

/**
 * Tests for {@link SqliteBorrowerHistory}: the loan history the eligibility rules and the
 * risk grade read is taken from the customer's stored loans and snapshots (BR-03, BR-04,
 * BR-05, BR-09).
 */
class SqliteBorrowerHistoryTest {

    @TempDir
    private Path dir;

    private SqliteDatabase database;

    @BeforeEach
    void seed() throws SQLException {
        database = new SqliteDatabase("jdbc:sqlite:" + dir.resolve("history.db"));
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO customer (id, full_name, date_of_birth,"
                + " monthly_income) VALUES ('C-1', 'Ayesha Khan', '1990-05-01', 5000000),"
                + " ('C-2', 'Bilal Ahmed', '1985-02-10', 4000000)");
            statement.executeUpdate("INSERT INTO loan_product (code, product_type,"
                + " annual_rate_bp, min_amount, max_amount, min_tenure_months, max_tenure_months)"
                + " VALUES ('FLAT', 'FLAT_RATE', 1800, 1000000, 50000000, 3, 24)");
            statement.executeUpdate("INSERT INTO loan (id, customer_id, product_code, principal,"
                + " outstanding, status, risk_grade, disbursed_on, closed_on) VALUES"
                + " ('LN-1', 'C-1', 'FLAT', 300000, 200000, 'ACTIVE', 'B', '2026-01-10', NULL),"
                + " ('LN-2', 'C-1', 'FLAT', 300000, 0, 'CLOSED', 'B', '2025-01-10', '2025-12-10'),"
                + " ('LN-3', 'C-1', 'FLAT', 300000, 250000, 'WRITTEN_OFF', 'C', '2024-01-10',"
                + " '2024-11-30'),"
                + " ('LN-4', 'C-2', 'FLAT', 300000, 300000, 'ACTIVE', 'B', '2026-06-01', NULL)");
            statement.executeUpdate("INSERT INTO instalment (loan_id, sequence, due_date,"
                + " principal, interest) VALUES"
                + " ('LN-1', 1, '2026-02-10', 100000, 9000),"
                + " ('LN-1', 2, '2026-03-10', 100000, 4500),"
                + " ('LN-1', 3, '2026-04-10', 100000, 4500)");
            statement.executeUpdate("INSERT INTO delinquency_snapshot (loan_id, business_date,"
                + " days_past_due, classification) VALUES"
                + " ('LN-1', '2026-03-01', 19, 'WATCH'),"
                + " ('LN-3', '2024-06-01', 95, 'LOSS'),"
                + " ('LN-4', '2026-09-01', 120, 'LOSS')");
        }
    }

    @Test
    @DisplayName("a customer with no loans has no history")
    void unknownCustomerHasNoHistory() {
        assertEquals(BorrowerHistory.none(), new SqliteBorrowerHistory(database).historyOf("C-9"));
    }

    @Test
    @DisplayName("history counts active and earlier loans, a write-off and the worst days past due")
    void historyFromStoredLoans() {
        final BorrowerHistory history = new SqliteBorrowerHistory(database).historyOf("C-1");

        assertEquals(1, history.activeLoans());
        assertEquals(3, history.earlierLoans());
        assertTrue(history.priorWriteOff());
        assertEquals(95, history.worstDaysPastDue());
    }

    @Test
    @DisplayName("an active loan's regular monthly instalment counts towards the burden (BR-04)")
    void existingInstalmentsOfActiveLoans() {
        final BorrowerHistory history = new SqliteBorrowerHistory(database).historyOf("C-1");

        assertEquals(Money.of(new BigDecimal("1045.00")), history.existingMonthlyInstalments());
    }
}
