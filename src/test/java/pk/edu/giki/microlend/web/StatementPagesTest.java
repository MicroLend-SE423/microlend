package pk.edu.giki.microlend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.ledger.EntryType;
import pk.edu.giki.microlend.ledger.InvalidRepaymentException;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.reporting.StatementRenderer;

/**
 * Tests for {@link StatementFormPage} and {@link StatementPage} wired via {@link TellerWebServer#route}
 * (contract C-1, FR-28, BR-35).
 */
class StatementPagesTest {

    private final List<LedgerEntry> entries = new ArrayList<>();
    private final HttpClient client = HttpClient.newHttpClient();
    private TellerWebServer server;

    private static Money money(final String amount) {
        return Money.of(new BigDecimal(amount));
    }

    @BeforeEach
    void start() throws IOException {
        final StatementRenderer renderer =
            new StatementRenderer(id -> List.copyOf(entries), ZoneOffset.UTC);
        server = new TellerWebServer(
            command -> {
                throw new InvalidRepaymentException("not used", "0", "cash");
            },
            date -> {
                throw new IllegalStateException("not used");
            },
            new OperatorContext(), 0);
        server.route(HttpMethod.GET, "/statement", new StatementFormPage())
            .route(HttpMethod.POST, "/statement", new StatementPage(renderer));
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    private HttpResponse<String> get(final String path) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(URI.create(server.baseUrl() + path)).build(),
            HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(final String path, final Map<String, String> form)
        throws IOException, InterruptedException {
        final String body = form.entrySet().stream()
            .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "="
                + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
            .collect(Collectors.joining("&"));
        return client.send(HttpRequest.newBuilder(URI.create(server.baseUrl() + path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(),
            HttpResponse.BodyHandlers.ofString());
    }

    @Test
    @DisplayName("GET /statement shows the loan id and date-range form")
    void showsStatementForm() throws Exception {
        final HttpResponse<String> response = get("/statement");
        assertEquals(200, response.statusCode());
        for (final String field : List.of("loanId", "from", "to")) {
            assertTrue(response.body().contains("name=\"" + field + "\""), field);
        }
    }

    @Test
    @DisplayName("POST /statement renders entries and customer-facing running balances")
    void rendersStatement() throws Exception {
        final LoanId loan = LoanId.of("LN-10");
        final Instant day1 = Instant.parse("2027-03-01T10:00:00Z");
        final Instant day2 = Instant.parse("2027-03-10T10:00:00Z");
        entries.add(LedgerEntry.debit(loan, EntryType.PRINCIPAL_DISBURSEMENT, money("5000.00"), day1));
        entries.add(LedgerEntry.credit(loan, EntryType.DISBURSEMENT_PAYOUT, money("5000.00"), day1));
        entries.add(LedgerEntry.debit(loan, EntryType.PAYMENT_RECEIVED, money("1000.00"), day2));
        entries.add(LedgerEntry.credit(loan, EntryType.PRINCIPAL_REPAYMENT, money("1000.00"), day2));

        final Map<String, String> form = new LinkedHashMap<>();
        form.put("loanId", "LN-10");
        form.put("from", "2027-03-05");
        form.put("to", "2027-03-15");
        final HttpResponse<String> response = post("/statement", form);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("LN-10"), response.body());
        assertTrue(response.body().contains("5000.00"), response.body());
        assertTrue(response.body().contains("4000.00"), response.body());
        assertTrue(response.body().contains("PRINCIPAL_REPAYMENT"), response.body());
    }

    @Test
    @DisplayName("POST /statement rejects invalid dates, blank loan id, or start after end with 400 and escapes input")
    void rejectsMalformedStatementInput() throws Exception {
        assertEquals(400, post("/statement",
            Map.of("loanId", " ", "from", "2027-03-01", "to", "2027-03-10")).statusCode());
        assertEquals(400, post("/statement",
            Map.of("loanId", "LN-1", "from", "bad", "to", "2027-03-10")).statusCode());
        final HttpResponse<String> inverted = post("/statement",
            Map.of("loanId", "<script>x</script>", "from", "2027-03-15", "to", "2027-03-10"));
        assertEquals(400, inverted.statusCode());
        assertFalse(inverted.body().contains("<script>"), inverted.body());
    }
}
