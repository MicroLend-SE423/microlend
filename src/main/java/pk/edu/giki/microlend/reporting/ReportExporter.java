package pk.edu.giki.microlend.reporting;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Role for exporting a {@link PortfolioReport} to a file (M1 section 3.2 View 4, FR-32).
 */
public interface ReportExporter {

    /**
     * Exports the report to {@code destination}.
     *
     * @param report the portfolio report to export
     * @param destination target file path
     * @throws IOException if the destination cannot be written
     * @throws NullPointerException if either argument is null
     */
    void export(PortfolioReport report, Path destination) throws IOException;
}
