package pk.edu.giki.microlend.web;

/**
 * Building blocks shared by every page: the document frame, a form field, the
 * link back to the teller form, and HTML escaping of anything a user typed.
 */
public final class Html {

    private Html() {
    }

    /**
     * Wraps a body in a complete HTML document.
     *
     * @param title the page title, not escaped, so it must not contain user input
     * @param body the HTML body
     * @return the document
     */
    public static String page(final String title, final String body) {
        return "<!doctype html><html><head><meta charset=\"utf-8\"><title>MicroLend - "
            + title + "</title></head><body><h1>" + title + "</h1>" + body + "</body></html>";
    }

    /**
     * A labelled, required form input.
     *
     * @param label the visible label
     * @param name the field name sent with the form
     * @param type the input type, for example {@code "text"} or {@code "date"}
     * @return the HTML
     */
    public static String field(final String label, final String name, final String type) {
        return "<p><label>" + label + " <input type=\"" + type + "\" name=\"" + name
            + "\" required></label></p>";
    }

    /**
     * The link back to the teller form.
     *
     * @return the HTML
     */
    public static String backLink() {
        return "<p><a href=\"/\">Back to the form</a></p>";
    }

    /**
     * Escapes text for safe inclusion in HTML.
     *
     * @param text the text, possibly null
     * @return the escaped text, or an empty string for null
     */
    public static String escape(final String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
