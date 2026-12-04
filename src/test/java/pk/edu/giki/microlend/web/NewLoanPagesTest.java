package pk.edu.giki.microlend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.CompositionRoot;
import pk.edu.giki.microlend.persistence.DemoData;
import pk.edu.giki.microlend.persistence.SqliteDatabase;

/**
 * Tests for the new-loan pages (open item I-03, page half; FR-01 to FR-07, BR-08 to BR-10),
 * through the production wiring on SQLite with the demonstration products.
 */
class NewLoanPagesTest {

    @TempDir
    private Path dir;

    private SqliteDatabase database;
    private OpenLoanPage page;

    @BeforeEach
    void open() {
        database = new SqliteDatabase("jdbc:sqlite:" + dir.resolve("loans.db"));
        DemoData.seedProducts(database);
        page = new OpenLoanPage(
            CompositionRoot.production(database, () -> "teller").originationService());
    }

    private static Map<String, String> form(final String dateOfBirth, final String product,
                                            final String amount) {
        final Map<String, String> form = new HashMap<>();
        form.put(OpenLoanPage.CUSTOMER_ID, "35202-1234567-1");
        form.put(OpenLoanPage.FULL_NAME, "Ayesha Khan");
        form.put(OpenLoanPage.DATE_OF_BIRTH, dateOfBirth);
        form.put(OpenLoanPage.MONTHLY_INCOME, "100000.00");
        form.put(OpenLoanPage.PRODUCT, product);
        form.put(OpenLoanPage.AMOUNT, amount);
        form.put(OpenLoanPage.TENURE_MONTHS, "12");
        form.put(OpenLoanPage.GRACE_MONTHS, "0");
        form.put(OpenLoanPage.DISBURSEMENT_DATE, "2026-12-07");
        return form;
    }

    private WebResponse post(final Map<String, String> form) {
        return page.handle(new WebRequest("POST", "/loans", form));
    }

    private List<String> loanRow() throws SQLException {
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement();
             ResultSet row = statement.executeQuery(
                 "SELECT id, risk_grade, annual_rate_bp, principal FROM loan")) {
            return row.next()
                ? List.of(row.getString(1), row.getString(2), row.getString(3), row.getString(4))
                : List.of();
        }
    }

    @Test
    @DisplayName("GET /loans/new shows a form posting every field to /loans")
    void formHasEveryField() {
        final WebResponse form = new NewLoanFormPage()
            .handle(new WebRequest("GET", "/loans/new", Map.of()));

        assertEquals(WebResponse.OK, form.status());
        assertTrue(form.html().contains("action=\"/loans\""));
        for (final String field : List.of(OpenLoanPage.CUSTOMER_ID, OpenLoanPage.FULL_NAME,
            OpenLoanPage.DATE_OF_BIRTH, OpenLoanPage.MONTHLY_INCOME, OpenLoanPage.PRODUCT,
            OpenLoanPage.AMOUNT, OpenLoanPage.TENURE_MONTHS, OpenLoanPage.GRACE_MONTHS,
            OpenLoanPage.DISBURSEMENT_DATE)) {
            assertTrue(form.html().contains("name=\"" + field + "\""), field);
        }
    }

    @Test
    @DisplayName("an eligible application opens the loan and shows its id, grade, rate and"
        + " 12-instalment schedule")
    void approvedApplicationOpensTheLoan() throws SQLException {
        final WebResponse answer = post(form("1990-01-15", "FLAT-18", "100000.00"));

        assertEquals(WebResponse.OK, answer.status());
        final List<String> loan = loanRow();
        assertEquals(4, loan.size(), "one loan row written");
        assertTrue(answer.html().contains(loan.get(0)), "the new loan's id");
        assertTrue(answer.html().contains("grade " + loan.get(1)));
        assertTrue(answer.html().contains(
            new BigDecimal(loan.get(2)).movePointLeft(2).toPlainString() + "%"));
        assertEquals(1 + 12, answer.html().split("<tr>", -1).length - 1,
            "a header row and one row per instalment");
    }

    @Test
    @DisplayName("BR-08: a rejected application shows its reason (422) and records nothing")
    void rejectionShowsTheReason() throws SQLException {
        final WebResponse answer = post(form("2010-01-15", "FLAT-18", "100000.00"));

        assertEquals(WebResponse.UNPROCESSABLE, answer.status());
        assertTrue(answer.html().contains("AGE"));
        assertEquals(List.of(), loanRow());
    }

    @Test
    @Timeout(5)
    @DisplayName("malformed input is 400 and records nothing; an exponent amount is refused"
        + " before any arithmetic (DEF-034)")
    void malformedInputIs400() throws SQLException {
        assertEquals(WebResponse.BAD_REQUEST,
            post(form("1990-01-15", "FLAT-18", "1e10000000")).status());
        assertEquals(WebResponse.BAD_REQUEST,
            post(form("15/01/1990", "FLAT-18", "100000.00")).status());
        assertEquals(WebResponse.BAD_REQUEST,
            post(form("1990-01-15", "FLAT-18", "-5.00")).status());
        assertEquals(List.of(), loanRow());
    }

    /**
     * Review of #35: {@code LocalDate.parse} accepts a signed year of more than four digits,
     * so the date parses, and adding the tenure to it then throws {@code DateTimeException}
     * (not a parse exception), which reached the server and dropped the connection.
     */
    @Test
    @DisplayName("a disbursement date in year 999999999 is 400 and records nothing")
    void yearOutOfRangeIs400() throws SQLException {
        final Map<String, String> farFuture = form("1990-01-15", "FLAT-18", "100000.00");
        farFuture.put(OpenLoanPage.DISBURSEMENT_DATE, "+999999999-12-01");

        assertEquals(WebResponse.BAD_REQUEST, post(farFuture).status());
        assertEquals(List.of(), loanRow());
    }

    @Test
    @DisplayName("a storage failure is 503 and the page still answers")
    void storageFailureIs503() throws SQLException {
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE loan RENAME TO loan_unavailable");
        }

        assertEquals(WebResponse.UNAVAILABLE,
            post(form("1990-01-15", "FLAT-18", "100000.00")).status());
    }

    @Test
    @DisplayName("an unknown product is 400 and records nothing")
    void unknownProductIs400() throws SQLException {
        final WebResponse answer = post(form("1990-01-15", "NO-SUCH", "100000.00"));

        assertEquals(WebResponse.BAD_REQUEST, answer.status());
        assertTrue(answer.html().contains("NO-SUCH"));
        assertEquals(List.of(), loanRow());
    }

    @Test
    @DisplayName("typed text is escaped in the answer")
    void echoedTextIsEscaped() {
        final WebResponse answer = post(form("1990-01-15", "<b>X</b>", "100000.00"));

        assertTrue(answer.html().contains("&lt;b&gt;X&lt;/b&gt;"));
        assertFalse(answer.html().contains("<b>X</b>"));
    }
}
