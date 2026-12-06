package pk.edu.giki.microlend.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.CompositionRoot;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.origination.Borrower;
import pk.edu.giki.microlend.origination.NewLoanRequest;
import pk.edu.giki.microlend.origination.OpenedLoan;
import pk.edu.giki.microlend.reporting.PortfolioLoan;

/**
 * Tests for {@link SqlitePortfolioReader}: reads loans and their schedules for portfolio
 * reporting (FR-29, FR-30).
 */
class SqlitePortfolioReaderTest {

    @TempDir
    private Path dir;

    private static Money money(final String amount) {
        return Money.of(new BigDecimal(amount));
    }

    @Test
    @DisplayName("an empty database returns an empty portfolio")
    void emptyDatabase() {
        final SqliteDatabase database = new SqliteDatabase("jdbc:sqlite:" + dir.resolve("empty.db"));
        assertTrue(new SqlitePortfolioReader(database).allLoans().isEmpty());
    }

    @Test
    @DisplayName("reads opened loans with their disbursement date, principal and schedule")
    void readsOpenedLoansAndSchedules() {
        final SqliteDatabase database = new SqliteDatabase("jdbc:sqlite:" + dir.resolve("port.db"));
        DemoData.seedProducts(database);
        final CompositionRoot root = CompositionRoot.production(database, () -> "teller.amina");
        final LocalDate disbursed = LocalDate.of(2027, 1, 15);
        final OpenedLoan loan = root.originationService().originate(new NewLoanRequest(
            new Borrower("C-1", "Ayesha Khan", LocalDate.of(1990, 5, 1), money("50000.00")),
            "FLAT-18", money("100000.00"), 6, 0, disbursed)).loan().orElseThrow();

        final List<PortfolioLoan> loaded = new SqlitePortfolioReader(database).allLoans();

        assertEquals(1, loaded.size());
        assertEquals(loan.id(), loaded.get(0).loanId());
        assertEquals(disbursed, loaded.get(0).disbursedOn());
        assertEquals(loan.principal(), loaded.get(0).principal());
        assertEquals(6, loaded.get(0).instalments().size());
    }
}
