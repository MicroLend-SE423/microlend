package pk.edu.giki.microlend.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.products.Instalment;
import pk.edu.giki.microlend.reporting.PortfolioLoan;
import pk.edu.giki.microlend.reporting.PortfolioReader;

/**
 * SQLite implementation of {@link PortfolioReader} over the {@code loan} and
 * {@code instalment} tables (FR-29, FR-30).
 */
public final class SqlitePortfolioReader implements PortfolioReader {

    private static final String SELECT_LOANS =
        "SELECT id, disbursed_on, principal FROM loan ORDER BY id";
    private static final String SELECT_INSTALMENTS =
        "SELECT sequence, due_date, principal, interest FROM instalment"
            + " WHERE loan_id = ? ORDER BY sequence";

    private final SqliteDatabase database;

    /**
     * Creates the portfolio reader over a database handle.
     *
     * @param database the database holding the {@code loan} and {@code instalment} tables
     * @throws NullPointerException if the database is null
     */
    public SqlitePortfolioReader(final SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "database is required");
    }

    @Override
    public List<PortfolioLoan> allLoans() {
        try (Connection connection = database.connect();
             Statement selectLoans = connection.createStatement();
             ResultSet loanRows = selectLoans.executeQuery(SELECT_LOANS)) {
            final List<PortfolioLoan> loans = new ArrayList<>();
            while (loanRows.next()) {
                final LoanId loanId = LoanId.of(loanRows.getString("id"));
                final LocalDate disbursedOn = LocalDate.parse(loanRows.getString("disbursed_on"));
                final Money principal = Paisa.toMoney(loanRows.getLong("principal"));
                loans.add(new PortfolioLoan(loanId, disbursedOn, principal,
                    instalmentsFor(connection, loanId)));
            }
            return List.copyOf(loans);
        } catch (SQLException e) {
            throw new PersistenceException("could not read portfolio loans", e);
        }
    }

    private static List<Instalment> instalmentsFor(final Connection connection, final LoanId loanId)
        throws SQLException {
        final List<Instalment> instalments = new ArrayList<>();
        try (PreparedStatement select = connection.prepareStatement(SELECT_INSTALMENTS)) {
            select.setString(1, loanId.value());
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    instalments.add(new Instalment(
                        rows.getInt("sequence"),
                        LocalDate.parse(rows.getString("due_date")),
                        Paisa.toMoney(rows.getLong("principal")),
                        Paisa.toMoney(rows.getLong("interest"))));
                }
            }
        }
        return instalments;
    }
}
