package pk.edu.giki.microlend.web;

import java.util.Optional;

/** The HTTP methods the local web interface answers. */
public enum HttpMethod {

    /** Shows a page or a form. */
    GET,

    /** Submits a form. */
    POST;

    /**
     * Finds the method a request names.
     *
     * @param name the request method, for example {@code "GET"}
     * @return the method, or empty if the interface does not answer it
     */
    public static Optional<HttpMethod> named(final String name) {
        for (final HttpMethod method : values()) {
            if (method.name().equals(name)) {
                return Optional.of(method);
            }
        }
        return Optional.empty();
    }
}
