package pk.edu.giki.microlend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.delinquency.EodReport;
import pk.edu.giki.microlend.ledger.EntryType;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.ledger.RepaymentCommand;
import pk.edu.giki.microlend.persistence.SqliteDatabase;
import pk.edu.giki.microlend.persistence.SqliteLedgerRepository;
import pk.edu.giki.microlend.persistence.SqliteScheduleRepository;
import pk.edu.giki.microlend.products.Instalment;
import pk.edu.giki.microlend.products.Schedule;

/**
 * Regression test for end-of-day write-off (BR-32, FR-25) on the production wiring: a borrower
 * who pays every instalment on its due date is never past due, so is never written off. Days
 * past due depend on paid-to-date (DEF-024): if paid instalments were still listed as owed,
 * the first one would be more than 180 days past due here and the loan would be written off.
 */
class OnTimePayerWriteOffTest {

    private static final LoanId LOAN = LoanId.of("LN-1");
    private static final int TENURE = 12;
    private static final int PAID_ON_TIME = 7;

    @TempDir
    private Path dir;

    private SqliteDatabase database;

    private static Money money(final String amount) {
        return Money.of(new BigDecimal(amount));
    }

    private static LocalDate dueDate(final int sequence) {
        return LocalDate.of(2026, 1, 1).plusMonths(sequence);
    }

    @BeforeEach
    void seed() throws SQLException {
        database = new SqliteDatabase("jdbc:sqlite:" + dir.resolve("app.db"));
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO customer (id, full_name, date_of_birth,"
                + " monthly_income) VALUES ('C-1', 'Test Borrower', '1990-01-15', 6000000)");
            statement.executeUpdate("INSERT INTO loan_product (code, product_type,"
                + " annual_rate_bp, min_amount, max_amount, min_tenure_months, max_tenure_months)"
                + " VALUES ('FLAT', 'FLAT_RATE', 2400, 100000, 50000000, 3, 24)");
            statement.executeUpdate("INSERT INTO loan (id, customer_id, product_code, principal,"
                + " outstanding, status, risk_grade, disbursed_on) VALUES ('LN-1', 'C-1', 'FLAT',"
                + " 300000, 300000, 'ACTIVE', 'A', '2026-01-01')");
        }
        // 3,000.00 at 24% flat over 12 months: 250.00 principal and 60.00 interest a month.
        final List<Instalment> instalments = new ArrayList<>();
        for (int sequence = 1; sequence <= TENURE; sequence++) {
            instalments.add(new Instalment(sequence, dueDate(sequence), money("250.00"),
                money("60.00")));
        }
        new SqliteScheduleRepository(database).save(LOAN, new Schedule(instalments));
    }

    @Test
    @DisplayName("BR-32: a borrower who pays each instalment on its due date is not written off")
    void onTimePayerIsNotWrittenOff() {
        final CompositionRoot root = CompositionRoot.production(database, () -> "teller.amina");
        for (int sequence = 1; sequence <= PAID_ON_TIME; sequence++) {
            root.tellerPoster().post(
                RepaymentCommand.cash(LOAN, money("310.00"), dueDate(sequence)));
        }

        // 2 Aug 2026 is 182 days after the first due date (1 Feb); instalment 8 is not yet due.
        final EodReport report = root.endOfDayEngine().run(LocalDate.of(2026, 8, 2));

        assertEquals(List.of(), report.writeOffsDue());
        assertEquals(Money.ZERO, report.penaltyAccrued());
        final List<EntryType> types = new SqliteLedgerRepository(database).entriesFor(LOAN)
            .stream().map(LedgerEntry::type).toList();
        assertFalse(types.contains(EntryType.WRITE_OFF));
    }
}
