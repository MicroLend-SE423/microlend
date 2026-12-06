package pk.edu.giki.microlend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.ledger.InvalidRepaymentException;
import pk.edu.giki.microlend.products.Instalment;
import pk.edu.giki.microlend.reporting.PortfolioLoan;
import pk.edu.giki.microlend.reporting.PortfolioReporter;

/**
 * Tests for {@link PortfolioFormPage} and {@link PortfolioPage} wired via {@link TellerWebServer#route}
 * (contract C-1, FR-29, FR-30, BR-36 to BR-39).
 */
class PortfolioPagesTest {

    private static final LocalDate AS_AT = LocalDate.of(2027, 4, 10);
    private final HttpClient client = HttpClient.newHttpClient();
    private TellerWebServer server;

    private static Money money(final String amount) {
        return Money.of(new BigDecimal(amount));
    }

    @BeforeEach
    void start() throws IOException {
        final List<PortfolioLoan> loans = List.of(
            new PortfolioLoan(LoanId.of("LN-31"), LocalDate.of(2027, 2, 10), money("7500.00"),
                List.of(new Instalment(1, AS_AT.minusDays(31), money("7500.00"), Money.ZERO))),
            new PortfolioLoan(LoanId.of("LN-STD"), LocalDate.of(2027, 3, 10), money("92500.00"),
                List.of(new Instalment(1, AS_AT, money("92500.00"), Money.ZERO))));
        final PortfolioReporter reporter =
            new PortfolioReporter(() -> loans, id -> List.of(), ZoneOffset.UTC);

        server = new TellerWebServer(
            command -> {
                throw new InvalidRepaymentException("not used", "0", "cash");
            },
            date -> {
                throw new IllegalStateException("not used");
            },
            new OperatorContext(), 0);
        server.route(HttpMethod.GET, "/portfolio", new PortfolioFormPage())
            .route(HttpMethod.POST, "/portfolio", new PortfolioPage(reporter));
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
    @DisplayName("GET /portfolio shows the business-date form")
    void showsPortfolioForm() throws Exception {
        final HttpResponse<String> response = get("/portfolio");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("name=\"asAt\""), response.body());
    }

    @Test
    @DisplayName("POST /portfolio shows PAR30, provision coverage, collection efficiency and loan rows")
    void rendersPortfolioReport() throws Exception {
        final HttpResponse<String> response =
            post("/portfolio", Map.of("asAt", AS_AT.toString()));
        assertEquals(200, response.statusCode());
        final String body = response.body();
        assertTrue(body.contains("2027-04-10"), body);
        assertTrue(body.contains("7.50%"), body);
        assertTrue(body.contains("37.33%"), body);
        assertTrue(body.contains("0.00%"), body);
        assertTrue(body.contains("LN-31"), body);
        assertTrue(body.contains("LN-STD"), body);
    }

    @Test
    @DisplayName("POST /portfolio rejects an invalid business date with 400")
    void rejectsMalformedDate() throws Exception {
        assertEquals(400, post("/portfolio", Map.of("asAt", "10/04/2027")).statusCode());
    }
}
