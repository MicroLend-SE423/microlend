package pk.edu.giki.microlend.web;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Maps a method and a path to the page that answers it (M3 contract C-1).
 *
 * <p>An unknown path is answered 404 and a known path asked with another
 * method 405, so pages never repeat that routing logic. Routes are added while
 * the server is being set up; dispatch is safe from several request threads.</p>
 */
public final class RouteTable {

    private final Map<String, Map<HttpMethod, PageHandler>> byPath = new ConcurrentHashMap<>();

    /**
     * Adds a page.
     *
     * @param method the method the page answers
     * @param path the path, starting with {@code /}
     * @param handler the page
     * @return this table, so routes can be listed one per line
     * @throws IllegalArgumentException if the path does not start with {@code /}, or
     *     the method and path already have a page
     * @throws NullPointerException if any argument is null
     */
    public RouteTable route(final HttpMethod method, final String path, final PageHandler handler) {
        Objects.requireNonNull(method, "method is required");
        Objects.requireNonNull(path, "path is required");
        Objects.requireNonNull(handler, "handler is required");
        if (!path.startsWith("/")) {
            throw new IllegalArgumentException("a path starts with '/', got " + path);
        }
        // Copy on write: a published map is never changed, so dispatch needs no lock.
        byPath.compute(path, (samePath, existing) -> {
            final Map<HttpMethod, PageHandler> methods = new EnumMap<>(HttpMethod.class);
            if (existing != null) {
                methods.putAll(existing);
            }
            if (methods.putIfAbsent(method, handler) != null) {
                throw new IllegalArgumentException(method + " " + path + " already has a page");
            }
            return methods;
        });
        return this;
    }

    /**
     * Answers a request with the page registered for its method and path.
     *
     * @param request the request
     * @return the page's response, or a 404 or 405 page
     */
    public WebResponse dispatch(final WebRequest request) {
        final Map<HttpMethod, PageHandler> methods = byPath.get(request.path());
        if (methods == null) {
            return new WebResponse(WebResponse.NOT_FOUND,
                Html.page("Not found", "<p>No such page.</p>"));
        }
        final Optional<PageHandler> handler = HttpMethod.named(request.method()).map(methods::get);
        return handler.map(page -> page.handle(request))
            .orElseGet(() -> new WebResponse(WebResponse.METHOD_NOT_ALLOWED,
                Html.page("Method not allowed", "<p>Use the form.</p>" + Html.backLink())));
    }
}
