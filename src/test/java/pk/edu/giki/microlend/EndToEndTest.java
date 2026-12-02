package pk.edu.giki.microlend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.delinquency.EodReport;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.ledger.LoanAccount;
import pk.edu.giki.microlend.ledger.PostingResult;
import pk.edu.giki.microlend.ledger.RepaymentCommand;
import pk.edu.giki.microlend.origination.Borrower;
import pk.edu.giki.microlend.origination.NewLoanRequest;
import pk.edu.giki.microlend.origination.OpenedLoan;
import pk.edu.giki.microlend.persistence.DemoData;
import pk.edu.giki.microlend.persistence.SqliteDatabase;
import pk.edu.giki.microlend.persistence.SqliteLedgerRepository;
import pk.edu.giki.microlend.persistence.SqliteLoanRepository;
import pk.edu.giki.microlend.products.Instalment;

/**
 * The whole loan life cycle through the production wiring on SQLite (CAPA-010): an
 * application is approved and opened with its schedule, the first instalment is paid at the
 * teller, and end of day processes the loan after the second falls due. Every step writes
 * balanced ledger lines (BR-23, QR-03).
 */
class EndToEndTest {

    private static final LocalDate DISBURSED = LocalDate.of(2027, 1, 15);

    @TempDir
    private Path dir;

    private static Money money(final String amount) {
        return Money.of(new BigDecimal(amount));
    }

    private static Money sum(final List<LedgerEntry> lines, final boolean debits) {
        Money total = Money.ZERO;
        for (final LedgerEntry line : lines) {
            total = total.plus(debits ? line.debit() : line.credit());
        }
        return total;
    }

    @Test
    @DisplayName("application, schedule, teller payment and end of day keep the ledger balanced")
    void applicationToEndOfDay() {
        final SqliteDatabase database =
            new SqliteDatabase("jdbc:sqlite:" + dir.resolve("life.db"));
        DemoData.seedProducts(database);
        final CompositionRoot root = CompositionRoot.production(database, () -> "teller.amina");

        final OpenedLoan loan = root.originationService().originate(new NewLoanRequest(
            new Borrower("35202-1234567-1", "Ayesha Khan", LocalDate.of(1990, 5, 1),
                money("50000.00")), "FLAT-18", money("100000.00"), 12, 0, DISBURSED))
            .loan().orElseThrow();
        final Instalment first = loan.schedule().instalments().get(0);

        final PostingResult paid = root.tellerPoster().post(
            RepaymentCommand.cash(loan.id(), first.total(), first.dueDate()));
        final EodReport report = root.endOfDayEngine().run(LocalDate.of(2027, 3, 20));

        assertEquals(first.principal(), paid.allocation().total().toPrincipal());
        assertEquals(1, report.recorded());
        assertTrue(report.failures().isEmpty());
        final LoanAccount account =
            new SqliteLoanRepository(database).findById(loan.id()).orElseThrow();
        assertEquals(loan.principal().minus(first.principal()), account.outstandingPrincipal());
        final List<LedgerEntry> lines = new SqliteLedgerRepository(database).entriesFor(loan.id());
        assertEquals(sum(lines, true), sum(lines, false));
        assertEquals(loan.principal(), lines.get(0).debit());
    }
}
