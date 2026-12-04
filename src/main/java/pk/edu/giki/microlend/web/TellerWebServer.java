package pk.edu.giki.microlend.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import pk.edu.giki.microlend.delinquency.EodReport;
import pk.edu.giki.microlend.ledger.RepaymentPoster;

/**
 * Minimal local web interface (queue item L-18; split into one class per page
 * by M3 contract C-1).
 *
 * <p>Built on the JDK's own {@code com.sun.net.httpserver}, so it needs no
 * dependency. It binds to the loopback interface only and is run from a
 * developer's machine; it is never deployed. This class only reads the request,
 * hands it to the {@link RouteTable} and writes the answer. Each page is its own
 * {@link PageHandler}; other modules add theirs with {@link #route}. Input is
 * validated in the pages and every value echoed back is HTML-escaped.</p>
 */
public final class TellerWebServer {

    private static final String CONTENT_TYPE = "Content-Type";
    private static final String HTML = "text/html; charset=utf-8";

    /**
     * The largest form body read, in bytes (DEF-014). The teller form has four short
     * fields, so anything larger is refused with 413 before it is decoded.
     */
    public static final int MAX_FORM_BYTES = 8 * 1024;

    /** Requests served at once, so tellers at several counters are not queued. */
    private static final int REQUEST_THREADS = 4;

    private final HttpServer server;
    private final ExecutorService requestThreads = Executors.newFixedThreadPool(REQUEST_THREADS);
    private final RouteTable routes = new RouteTable();

    /**
     * Creates the server with the teller form and the end-of-day pages; nothing
     * listens until {@link #start()}.
     *
     * @param tellerPoster the teller chain (Audit -> Timing -> Locking -> Core)
     * @param endOfDay runs end of day for a business date, normally
     *     {@code EndOfDayEngine::run}
     * @param operator the context the audit decorator reads the operator from
     * @param port the port on 127.0.0.1; 0 picks a free one
     * @throws IOException if the port cannot be bound
     * @throws NullPointerException if a collaborator is null
     */
    public TellerWebServer(final RepaymentPoster tellerPoster,
                           final Function<LocalDate, EodReport> endOfDay,
                           final OperatorContext operator, final int port) throws IOException {
        routes.route(HttpMethod.GET, "/", new TellerFormPage())
            .route(HttpMethod.POST, "/repayments", new RepaymentPage(tellerPoster, operator))
            .route(HttpMethod.GET, "/end-of-day", new EndOfDayFormPage())
            .route(HttpMethod.POST, "/end-of-day", new EndOfDayRunPage(endOfDay));
        this.server = HttpServer.create(
            new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        server.createContext("/", this::serve);
        server.setExecutor(requestThreads);
    }

    /**
     * Adds a page before the server starts (M3 contract C-1), for example
     * {@code server.route(HttpMethod.GET, "/statement", new StatementPage(...))}.
     *
     * @param method the method the page answers
     * @param path the page's path
     * @param page the page
     * @return this server, so pages can be added one per line
     * @throws IllegalArgumentException if the method and path already have a page,
     *     including a built-in one, or the path does not start with {@code /}
     */
    public TellerWebServer route(final HttpMethod method, final String path, final PageHandler page) {
        routes.route(method, path, page);
        return this;
    }

    /** Starts listening. */
    public void start() {
        server.start();
    }

    /** Stops listening at once and releases the request threads. */
    public void stop() {
        server.stop(0);
        requestThreads.shutdownNow();
    }

    /**
     * Returns the address the server listens on.
     *
     * @return for example {@code http://127.0.0.1:8080}
     */
    public String baseUrl() {
        final InetSocketAddress address = server.getAddress();
        return "http://" + address.getAddress().getHostAddress() + ":" + address.getPort();
    }

    private void serve(final HttpExchange exchange) throws IOException {
        final WebResponse answer = answer(exchange);
        final byte[] bytes = answer.html().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set(CONTENT_TYPE, HTML);
        exchange.sendResponseHeaders(answer.status(), bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private WebResponse answer(final HttpExchange exchange) throws IOException {
        final String method = exchange.getRequestMethod();
        final boolean post = HttpMethod.named(method).filter(HttpMethod.POST::equals).isPresent();
        final byte[] body = post
            ? exchange.getRequestBody().readNBytes(MAX_FORM_BYTES + 1) : new byte[0];
        if (body.length > MAX_FORM_BYTES) {
            return new WebResponse(WebResponse.PAYLOAD_TOO_LARGE, Html.page("Request too large",
                "<p>A form may send at most " + MAX_FORM_BYTES + " bytes.</p>" + Html.backLink()));
        }
        final Map<String, String> form;
        try {
            form = decodeForm(body);
        } catch (IllegalArgumentException malformedEscape) {
            return new WebResponse(WebResponse.BAD_REQUEST, Html.page("Malformed form",
                "<p>The form could not be read: it contains a malformed % escape.</p>"
                    + Html.backLink()));
        }
        return routes.dispatch(new WebRequest(method, exchange.getRequestURI().getPath(), form));
    }

    /**
     * Decodes an {@code application/x-www-form-urlencoded} body.
     *
     * @throws IllegalArgumentException if a field holds a malformed percent escape
     */
    private static Map<String, String> decodeForm(final byte[] bytes) {
        final Map<String, String> form = new HashMap<>();
        if (bytes.length == 0) {
            return form;
        }
        for (final String pair : new String(bytes, StandardCharsets.UTF_8).split("&")) {
            final int equals = pair.indexOf('=');
            if (equals > 0) {
                form.put(URLDecoder.decode(pair.substring(0, equals), StandardCharsets.UTF_8),
                    URLDecoder.decode(pair.substring(equals + 1), StandardCharsets.UTF_8));
            }
        }
        return form;
    }
}
