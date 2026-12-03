package pk.edu.giki.microlend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pk.edu.giki.microlend.ledger.InvalidRepaymentException;

/**
 * Tests that another module can add a page to the running teller server with
 * one line (M3 contract C-1), for example the statement, portfolio and
 * new-loan pages.
 */
class PageRegistrationTest {

    private final HttpClient client = HttpClient.newHttpClient();
    private TellerWebServer server;

    @BeforeEach
    void create() throws IOException {
        server = new TellerWebServer(
            command -> {
                throw new InvalidRepaymentException("not used here", "0", "cash");
            },
            date -> {
                throw new IllegalStateException("not used here");
            },
            new OperatorContext(), 0);
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    private HttpResponse<String> get(final String path) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(URI.create(server.baseUrl() + path)).build(),
            HttpResponse.BodyHandlers.ofString());
    }

    @Test
    @DisplayName("a page added before start is served next to the built-in pages")
    void addedPageIsServed() throws Exception {
        server.route(HttpMethod.GET, "/portfolio",
            request -> WebResponse.ok(Html.page("Portfolio", "<p>PAR30: 4.2%</p>")));
        server.start();

        final HttpResponse<String> added = get("/portfolio");
        assertEquals(200, added.statusCode());
        assertTrue(added.body().contains("PAR30: 4.2%"), added.body());
        assertEquals(200, get("/").statusCode(), "the teller form is still served");
    }

    @Test
    @DisplayName("a built-in page cannot be replaced by accident")
    void builtInRouteCannotBeOverwritten() {
        assertThrows(IllegalArgumentException.class, () -> server.route(HttpMethod.GET, "/",
            request -> WebResponse.ok(Html.page("Other", ""))));
    }
}
