package pk.edu.giki.microlend.reporting;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

/**
 * Exports a {@link PortfolioReport} as UTF-8 CSV with a header row and one row per loan
 * (FR-32, TC-REP-04).
 */
public final class CsvReportExporter implements ReportExporter {

    private static final String[] HEADER = {
        "loan_id",
        "as_at",
        "outstanding_principal",
        "days_past_due",
        "classification",
        "provision",
        "amount_due",
        "amount_collected"
    };

    @Override
    public void export(final PortfolioReport report, final Path destination) throws IOException {
        Objects.requireNonNull(report, "report is required");
        Objects.requireNonNull(destination, "destination path is required");
        final CSVFormat format = CSVFormat.DEFAULT.builder().setHeader(HEADER).build();
        try (BufferedWriter writer = Files.newBufferedWriter(destination, StandardCharsets.UTF_8);
             CSVPrinter csv = new CSVPrinter(writer, format)) {
            for (final PortfolioLoanSummary loan : report.loans()) {
                csv.printRecord(
                    loan.loanId().value(),
                    report.asAt().toString(),
                    loan.outstandingPrincipal().toPlainString(),
                    loan.daysPastDue(),
                    loan.classification().name(),
                    loan.provision().toPlainString(),
                    loan.amountDue().toPlainString(),
                    loan.amountCollected().toPlainString());
            }
        }
    }
}
