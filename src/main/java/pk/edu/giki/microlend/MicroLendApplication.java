package pk.edu.giki.microlend;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import pk.edu.giki.microlend.ledger.importing.ImportReport;
import pk.edu.giki.microlend.persistence.DemoData;
import pk.edu.giki.microlend.persistence.SqliteDatabase;
import pk.edu.giki.microlend.web.HttpMethod;
import pk.edu.giki.microlend.web.NewLoanFormPage;
import pk.edu.giki.microlend.web.OpenLoanPage;
import pk.edu.giki.microlend.web.OperatorContext;
import pk.edu.giki.microlend.web.PortfolioFormPage;
import pk.edu.giki.microlend.web.PortfolioPage;
import pk.edu.giki.microlend.web.StatementFormPage;
import pk.edu.giki.microlend.web.StatementPage;
import pk.edu.giki.microlend.web.TellerWebServer;

/**
 * Entry point for MicroLend.
 *
 * <p>Opens (or creates) the local SQLite file {@code microlend.db} in the
 * working directory and wires the application through {@link CompositionRoot}.
 * With no arguments it serves the teller web interface, including the end-of-day
 * and new-loan pages, on {@code http://127.0.0.1:8080}. With {@code import <HBL|MCB> <file>} it
 * imports one bank statement and prints what was posted. With {@code seed-demo} it adds
 * one demonstration product of each kind. The server listens on the loopback interface
 * only; nothing in this project is deployed.</p>
 */
public final class MicroLendApplication {

    private static final int PORT = 8080;
    private static final int IMPORT_ARGUMENTS = 3;
    private static final String SEED_DEMO = "seed-demo";

    private MicroLendApplication() {
        // Entry point only.
    }

    /**
     * Runs the application.
     *
     * @param args none to serve the web interface, {@code import <HBL|MCB> <file>}, or
     *     {@code seed-demo}
     * @throws IOException if the local port cannot be bound or the statement cannot be read
     */
    public static void main(final String[] args) throws IOException {
        final OperatorContext operator = new OperatorContext();
        final SqliteDatabase database = new SqliteDatabase("jdbc:sqlite:microlend.db");
        if (args.length == 1 && SEED_DEMO.equals(args[0])) {
            System.out.println("Demonstration products added: " + DemoData.seedProducts(database));
            return;
        }
        final CompositionRoot root = CompositionRoot.production(database, operator);
        if (args.length == IMPORT_ARGUMENTS && "import".equals(args[0])) {
            final Path file = Path.of(args[2]);
            try (Reader statement = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                final ImportReport report = root.importStatement(args[1], statement,
                    file.getFileName().toString());
                System.out.println("Posted " + report.posted() + "; refused as duplicates: "
                    + report.duplicateReferences());
            } finally {
                root.importAudit().forEach(line -> System.out.println("Audit " + line.at() + " "
                    + line.bank() + " " + line.sourceName() + ": " + line.outcome()));
            }
            return;
        }
        final TellerWebServer server = new TellerWebServer(root.tellerPoster(),
            root.endOfDayEngine()::run, operator, PORT)
            .route(HttpMethod.GET, "/loans/new", new NewLoanFormPage())
            .route(HttpMethod.POST, "/loans", new OpenLoanPage(root.originationService()))
            .route(HttpMethod.GET, "/statement", new StatementFormPage())
            .route(HttpMethod.POST, "/statement", new StatementPage(root.statementRenderer()))
            .route(HttpMethod.GET, "/portfolio", new PortfolioFormPage())
            .route(HttpMethod.POST, "/portfolio", new PortfolioPage(root.portfolioReporter()));
        server.start();
        System.out.println("MicroLend teller interface: " + server.baseUrl()
            + "  (local only; stop with Ctrl+C)");
    }
}
