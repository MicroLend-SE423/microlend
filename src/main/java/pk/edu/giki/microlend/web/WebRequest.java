package pk.edu.giki.microlend.web;

import java.util.Map;
import java.util.Objects;

/**
 * One request as a page handler sees it: the method, the path and the
 * submitted form fields, already decoded. Handlers never touch the JDK server's
 * exchange object, so each page can be tested on its own.
 *
 * @param method the request method as sent, for example {@code "POST"}
 * @param path the request path, for example {@code "/repayments"}
 * @param form the decoded form fields; empty for a GET
 */
public record WebRequest(String method, String path, Map<String, String> form) {

    /**
     * Validates and copies the request.
     *
     * @throws NullPointerException if any part is null
     */
    public WebRequest {
        Objects.requireNonNull(method, "method is required");
        Objects.requireNonNull(path, "path is required");
        form = Map.copyOf(Objects.requireNonNull(form, "form is required"));
    }

    /**
     * Returns a form field with surrounding spaces removed.
     *
     * @param name the field name
     * @return its trimmed value, or an empty string if it was not sent
     */
    public String field(final String name) {
        return form.getOrDefault(name, "").trim();
    }
}
