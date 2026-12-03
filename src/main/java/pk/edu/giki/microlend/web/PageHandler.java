package pk.edu.giki.microlend.web;

/**
 * One page of the local web interface for one method (M3 contract C-1).
 *
 * <p>A new page is a new class implementing this interface plus one
 * {@link TellerWebServer#route} call. Handlers must be safe to call from
 * several request threads at once.</p>
 */
@FunctionalInterface
public interface PageHandler {

    /**
     * Answers a request.
     *
     * @param request the method, path and decoded form fields
     * @return the status and the HTML to send back
     */
    WebResponse handle(WebRequest request);
}
