package pk.edu.giki.microlend.web;

import java.util.Objects;

/**
 * What a page handler answers: an HTTP status and an HTML document.
 *
 * @param status the HTTP status code
 * @param html the complete HTML document
 */
public record WebResponse(int status, String html) {

    /** The request succeeded. */
    public static final int OK = 200;

    /** The form input was malformed. */
    public static final int BAD_REQUEST = 400;

    /** The page, or the loan, does not exist. */
    public static final int NOT_FOUND = 404;

    /** The page exists but does not accept this method. */
    public static final int METHOD_NOT_ALLOWED = 405;

    /** The request body is larger than any form of this interface (DEF-014). */
    public static final int PAYLOAD_TOO_LARGE = 413;

    /** The request conflicts with the loan's state, such as a closed loan or a duplicate. */
    public static final int CONFLICT = 409;

    /** The input was well formed but a business rule refused it. */
    public static final int UNPROCESSABLE = 422;

    /** A back-end operation could not run at all. */
    public static final int UNAVAILABLE = 503;

    /**
     * Validates the response.
     *
     * @throws NullPointerException if the HTML is null
     */
    public WebResponse {
        Objects.requireNonNull(html, "html is required");
    }

    /**
     * A successful response.
     *
     * @param html the page
     * @return a 200 response
     */
    public static WebResponse ok(final String html) {
        return new WebResponse(OK, html);
    }
}
