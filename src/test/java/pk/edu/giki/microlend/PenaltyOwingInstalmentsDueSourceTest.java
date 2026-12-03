package pk.edu.giki.microlend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.delinquency.EodReport;
import pk.edu.giki.microlend.ledger.EntryType;
import pk.edu.giki.microlend.ledger.InstalmentDue;
import pk.edu.giki.microlend.ledger.InstalmentsDueSource;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.ledger.PostingResult;
import pk.edu.giki.microlend.ledger.RepaymentCommand;
import pk.edu.giki.microlend.persistence.SqliteDatabase;
import pk.edu.giki.microlend.persistence.SqliteScheduleRepository;
import pk.edu.giki.microlend.products.Instalment;
import pk.edu.giki.microlend.products.Schedule;

/**
 * Tests for {@link PenaltyOwingInstalmentsDueSource}: the penalty accrued at end of day and not
 * yet paid is owed on the oldest instalment due, so a payment clears it first (BR-18, FR-13).
 */
class PenaltyOwingInstalmentsDueSourceTest {

    private static final LoanId LOAN = LoanId.of("LN-1");
    private static final LocalDate TODAY = LocalDate.of(2027, 3, 12);
    private static final Instant AT = Instant.parse("2027-03-12T18:00:00Z");
    private static final InstalmentsDueSource TWO_DUE = (loan, date) -> List.of(
        due(1, LocalDate.of(2027, 2, 10)), due(2, LocalDate.of(2027, 3, 10)));

    private final List<LedgerEntry> ledger = new ArrayList<>();

    @TempDir
    private Path dir;

    private static Money money(final String amount) {
        return Money.of(new BigDecimal(amount));
    }

    private static InstalmentDue due(final int sequence, final LocalDate dueDate) {
        return new InstalmentDue(sequence, dueDate, Money.ZERO, Money.ZERO, money("150.00"),
            money("4000.00"));
    }

    private List<InstalmentDue> owing(final InstalmentsDueSource inner) {
        return new PenaltyOwingInstalmentsDueSource(inner, loan -> List.copyOf(ledger))
            .owing(LOAN, TODAY);
    }

    @Test
    @DisplayName("with no penalty on the ledger the instalments are unchanged")
    void noPenalty() {
        ledger.add(LedgerEntry.debit(LOAN, EntryType.PAYMENT_RECEIVED, money("100.00"), AT));

        assertEquals(TWO_DUE.owing(LOAN, TODAY), owing(TWO_DUE));
    }

    @Test
    @DisplayName("penalty accrued less penalty repaid is owed on the oldest instalment only")
    void unpaidPenaltyOnOldestInstalment() {
        ledger.add(LedgerEntry.debit(LOAN, EntryType.PENALTY_ACCRUAL, money("300.00"), AT));
        ledger.add(LedgerEntry.credit(LOAN, EntryType.PENALTY_INCOME, money("300.00"), AT));
        ledger.add(LedgerEntry.credit(LOAN, EntryType.PENALTY_REPAYMENT, money("100.00"), AT));

        final List<InstalmentDue> owing = owing(TWO_DUE);

        assertEquals(money("200.00"), owing.get(0).penalty());
        assertEquals(money("4000.00"), owing.get(0).principal());
        assertEquals(Money.ZERO, owing.get(1).penalty());
    }

    @Test
    @DisplayName("a reversed accrual is not owed (BR-24)")
    void reversedAccrualIsNotOwed() {
        final LedgerEntry accrual =
            LedgerEntry.debit(LOAN, EntryType.PENALTY_ACCRUAL, money("300.00"), AT);
        ledger.add(accrual);
        ledger.add(LedgerEntry.reversalOf(accrual, "accrued in error", AT));

        assertEquals(Money.ZERO, owing(TWO_DUE).get(0).penalty());
    }

    @Test
    @DisplayName("when nothing has fallen due, nothing is owed")
    void nothingDue() {
        ledger.add(LedgerEntry.debit(LOAN, EntryType.PENALTY_ACCRUAL, money("300.00"), AT));

        assertTrue(owing((loan, date) -> List.of()).isEmpty());
    }

    @Test
    @DisplayName("production wiring: a payment after end of day clears the accrued penalty first")
    void paymentClearsPenaltyFirst() throws SQLException {
        final SqliteDatabase database = new SqliteDatabase("jdbc:sqlite:" + dir.resolve("p.db"));
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO customer (id, full_name, date_of_birth,"
                + " monthly_income) VALUES ('C-1', 'Test Borrower', '1990-01-15', 6000000)");
            statement.executeUpdate("INSERT INTO loan_product (code, product_type, annual_rate_bp,"
                + " min_amount, max_amount, min_tenure_months, max_tenure_months)"
                + " VALUES ('FLAT', 'FLAT_RATE', 1800, 1000000, 50000000, 3, 24)");
            statement.executeUpdate("INSERT INTO loan (id, customer_id, product_code, principal,"
                + " outstanding, status, risk_grade, disbursed_on) VALUES ('LN-1', 'C-1', 'FLAT',"
                + " 1200000, 1200000, 'ACTIVE', 'A', '2027-01-10')");
        }
        new SqliteScheduleRepository(database).save(LOAN, new Schedule(List.of(
            new Instalment(1, LocalDate.of(2027, 2, 10), money("4000.00"), money("150.00")),
            new Instalment(2, LocalDate.of(2027, 3, 10), money("4000.00"), money("150.00")),
            new Instalment(3, LocalDate.of(2027, 4, 10), money("4000.00"), money("150.00")))));
        final CompositionRoot root = CompositionRoot.production(database, () -> "teller.amina");

        final EodReport endOfDay = root.endOfDayEngine().run(TODAY);
        final PostingResult paid = root.tellerPoster().post(
            RepaymentCommand.cash(LOAN, money("500.00"), TODAY));

        assertTrue(endOfDay.penaltyAccrued().isGreaterThan(Money.ZERO));
        assertEquals(endOfDay.penaltyAccrued(), paid.allocation().total().toPenalty());
    }
}
