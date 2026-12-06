package pk.edu.giki.microlend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link RouteTable} (M3 contract C-1, SA-18): one handler per page,
 * chosen by method and path, so a new page is a new class and one line.
 */
class RouteTableTest {

    private static WebRequest request(final String method, final String path) {
        return new WebRequest(method, path, Map.of());
    }

    private static PageHandler answering(final String text) {
        return request -> WebResponse.ok(Html.page(text, "<p>" + text + "</p>"));
    }

    @Test
    @DisplayName("a request is answered by the handler registered for its method and path")
    void dispatchesByMethodAndPath() {
        final RouteTable routes = new RouteTable()
            .route(HttpMethod.GET, "/statement", answering("statement form"))
            .route(HttpMethod.POST, "/statement", answering("statement shown"));

        assertTrue(routes.dispatch(request("GET", "/statement")).html().contains("statement form"));
        assertTrue(routes.dispatch(request("POST", "/statement")).html().contains("statement shown"));
    }

    @Test
    @DisplayName("an unknown path is 404")
    void unknownPathIs404() {
        final RouteTable routes = new RouteTable().route(HttpMethod.GET, "/", answering("home"));

        assertEquals(WebResponse.NOT_FOUND, routes.dispatch(request("GET", "/nowhere")).status());
    }

    @Test
    @DisplayName("a known path with a method it does not accept is 405")
    void wrongMethodIs405() {
        final RouteTable routes = new RouteTable().route(HttpMethod.GET, "/", answering("home"));

        assertEquals(WebResponse.METHOD_NOT_ALLOWED,
            routes.dispatch(request("POST", "/")).status());
        assertEquals(WebResponse.METHOD_NOT_ALLOWED,
            routes.dispatch(request("DELETE", "/")).status());
    }

    @Test
    @DisplayName("registering the same method and path twice is refused")
    void duplicateRouteRefused() {
        final RouteTable routes = new RouteTable().route(HttpMethod.GET, "/", answering("home"));

        assertThrows(IllegalArgumentException.class,
            () -> routes.route(HttpMethod.GET, "/", answering("again")));
    }

    @Test
    @DisplayName("a path must start with a slash and a handler is required")
    void validatesRoutes() {
        final RouteTable routes = new RouteTable();

        assertThrows(IllegalArgumentException.class,
            () -> routes.route(HttpMethod.GET, "statement", answering("x")));
        assertThrows(NullPointerException.class,
            () -> routes.route(HttpMethod.GET, "/statement", null));
    }

    @Test
    @DisplayName("page helpers escape text that came from a user")
    void escapesUserText() {
        assertEquals("&lt;b&gt; &amp; &quot;x&quot; &#39;y&#39;",
            Html.escape("<b> & \"x\" 'y'"));
        assertEquals("", Html.escape(null));
    }
}
