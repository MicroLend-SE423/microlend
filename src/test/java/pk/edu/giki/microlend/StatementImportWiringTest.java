package pk.edu.giki.microlend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.common.LoanDomainException;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.ledger.InstalmentDue;
import pk.edu.giki.microlend.ledger.importing.ImportAuditLine;
import pk.edu.giki.microlend.ledger.importing.ImportReport;
import pk.edu.giki.microlend.ledger.importing.InvalidStatementException;
import pk.edu.giki.microlend.persistence.SqliteDatabase;
import pk.edu.giki.microlend.persistence.SqliteLoanRepository;

/**
 * The Adapter pattern in running code (I-04, FR-20, BR-25): a bank statement imported
 * through {@link CompositionRoot} reaches SQLite through the production import chain, with
 * the idempotency guard outermost. Each import, completed or refused, records one audit
 * line for its file (FR-31).
 */
class StatementImportWiringTest {

    private static final Clock CLOCK =
        Clock.fixed(Instant.parse("2026-10-06T10:00:00Z"), ZoneOffset.UTC);
    private static final Path HBL = Path.of("src/test/resources/statements/hbl-statement.csv");
    private static final String HEADER =
        "Txn Date,Reference No,Loan Ref,Narration,Amount (Paisa),Dr/Cr\n";
    private static final List<InstalmentDue> OWING = List.of(new InstalmentDue(1,
        LocalDate.of(2026, 10, 1), Money.ZERO, Money.ZERO, Money.ZERO, money("40000.00")));

    @TempDir
    private Path dir;

    private SqliteDatabase database;
    private CompositionRoot root;

    private static Money money(final String amount) {
        return Money.of(new BigDecimal(amount));
    }

    private static CompositionRoot rootOn(final SqliteDatabase database) {
        return new CompositionRoot(database, CLOCK, (loan, date) -> OWING,
            (loan, date) -> Money.ZERO, () -> "teller.amina");
    }

    private String url() {
        return "jdbc:sqlite:" + dir.resolve("import.db");
    }

    @BeforeEach
    void seed() throws SQLException {
        database = new SqliteDatabase(url());
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO customer (id, full_name, date_of_birth,"
                + " monthly_income) VALUES ('C-1', 'Test Borrower', '1990-01-15', 6000000)");
            statement.executeUpdate("INSERT INTO loan_product (code, product_type,"
                + " annual_rate_bp, min_amount, max_amount, min_tenure_months, max_tenure_months)"
                + " VALUES ('FLAT', 'FLAT_RATE', 2400, 1000000, 50000000, 3, 24)");
            for (final String loan : List.of("LN-0001", "LN-0002")) {
                statement.executeUpdate("INSERT INTO loan (id, customer_id, product_code,"
                    + " principal, outstanding, status, risk_grade, disbursed_on) VALUES ('"
                    + loan + "', 'C-1', 'FLAT', 5000000, 5000000, 'ACTIVE', 'A', '2026-09-01')");
            }
        }
        root = rootOn(database);
    }

    private ImportReport importHbl() throws IOException {
        try (Reader statement = Files.newBufferedReader(HBL, StandardCharsets.UTF_8)) {
            return root.importStatement("HBL", statement, "hbl-statement.csv");
        }
    }

    @Test
    @DisplayName("an HBL statement posts its credit rows to the loans it names")
    void importsThroughTheProductionChain() throws IOException {
        assertEquals(new ImportReport(2, List.of()), importHbl());
        assertEquals(money("47451.00"), new SqliteLoanRepository(database)
            .findById(LoanId.of("LN-0001")).orElseThrow().outstandingPrincipal());
    }

    @Test
    @DisplayName("BR-25: importing the same statement again posts nothing and lists the duplicates")
    void secondImportIsRefused() throws IOException {
        importHbl();
        assertEquals(new ImportReport(0, List.of("HBL-7781", "HBL-7782")), importHbl());
    }

    @Test
    @DisplayName("BR-25: after a restart, importing the same statement again posts nothing")
    void secondImportAfterRestartIsRefused() throws IOException {
        importHbl();
        root = rootOn(new SqliteDatabase(url()));
        assertEquals(new ImportReport(0, List.of("HBL-7781", "HBL-7782")), importHbl());
        assertEquals(money("47451.00"), new SqliteLoanRepository(database)
            .findById(LoanId.of("LN-0001")).orElseThrow().outstandingPrincipal());
    }

    @Test
    @DisplayName("a bank with no adapter is refused before anything is read")
    void unknownBank() {
        assertThrows(InvalidStatementException.class,
            () -> root.importStatement("UBL", new StringReader(""), "ubl.csv"));
    }

    @Test
    @DisplayName("the refusal names the file and the banks that are supported")
    void unknownBankMessageListsSupportedBanks() {
        final InvalidStatementException refused = assertThrows(InvalidStatementException.class,
            () -> root.importStatement("UBL", new StringReader(""), "ubl.csv"));

        assertTrue(refused.getMessage().contains("ubl.csv"));
        assertTrue(refused.getMessage().contains("no statement adapter for bank 'UBL';"
            + " expected HBL or MCB"));
    }

    @Test
    @DisplayName("a missing bank name is refused the same way, not with a null pointer")
    void missingBank() {
        assertThrows(InvalidStatementException.class,
            () -> root.importStatement(null, new StringReader(""), "none.csv"));
    }

    @Test
    @DisplayName("FR-31: each import records one audit line with the bank, the file and the result")
    void eachImportRecordsOneAuditLine() throws IOException {
        importHbl();
        importHbl();

        assertEquals(List.of(
            new ImportAuditLine("HBL", "hbl-statement.csv", CLOCK.instant(),
                "posted 2; duplicates refused: none"),
            new ImportAuditLine("HBL", "hbl-statement.csv", CLOCK.instant(),
                "posted 0; duplicates refused: HBL-7781, HBL-7782")),
            root.importAudit());
    }

    @Test
    @DisplayName("FR-31: a refused file records its audit line with the reason")
    void refusedImportIsAudited() {
        final InvalidStatementException refused = assertThrows(InvalidStatementException.class,
            () -> root.importStatement("UBL", new StringReader(""), "ubl.csv"));

        assertEquals(List.of(new ImportAuditLine("UBL", "ubl.csv", CLOCK.instant(),
            "refused after posting 0: " + refused.getMessage())), root.importAudit());
    }

    @Test
    @DisplayName("FR-31: a file refused part-way records how many rows it posted before the refusal")
    void refusalPartWayRecordsWhatWasPosted() {
        final String statement = HEADER
            + "04102026,HBL-7781,LN-0001,IBFT from customer,254900,CR\n"
            + "05102026,HBL-7782,LN-0002,Cash deposit at branch,100000,CR\n"
            + "05102026,HBL-7790,LN-9999,Cash deposit at branch,100000,CR\n";

        final LoanDomainException refused = assertThrows(LoanDomainException.class,
            () -> root.importStatement("HBL", new StringReader(statement), "partial.csv"));

        assertEquals(List.of(new ImportAuditLine("HBL", "partial.csv", CLOCK.instant(),
            "refused after posting 2: " + refused.getMessage())), root.importAudit());
    }

    @Test
    @DisplayName("FR-31 (TC-LED-09.3): a malformed 3-row file posts nothing and records exactly one line")
    void malformedFileRecordsOneLine() {
        final String statement = HEADER
            + "04102026,HBL-7781,LN-0001,IBFT from customer,254900,CR\n"
            + "05102026,HBL-7782,LN-0002,Cash deposit at branch,100000,CR\n"
            + "05102026,HBL-7790,LN-0002,Cash deposit at branch,not-a-number,CR\n";

        final InvalidStatementException refused = assertThrows(InvalidStatementException.class,
            () -> root.importStatement("HBL", new StringReader(statement), "malformed.csv"));

        assertEquals(List.of(new ImportAuditLine("HBL", "malformed.csv", CLOCK.instant(),
            "refused after posting 0: " + refused.getMessage())), root.importAudit());
    }
}
