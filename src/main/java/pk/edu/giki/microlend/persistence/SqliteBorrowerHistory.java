package pk.edu.giki.microlend.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import pk.edu.giki.microlend.origination.BorrowerHistory;
import pk.edu.giki.microlend.origination.BorrowerHistoryLookup;

/**
 * SQLite implementation of {@link BorrowerHistoryLookup}: a customer's history is read from
 * their stored loans and end-of-day snapshots in one query, inside the write transaction open
 * on this thread if there is one (DEF-048).
 *
 * <p>An active loan's regular monthly instalment is taken as its smallest instalment: the
 * first can carry interest accrued during a grace period (BR-13) and a bullet loan's last
 * carries the principal (BR-11), so neither is the regular monthly amount.</p>
 */
public final class SqliteBorrowerHistory implements BorrowerHistoryLookup {

    private static final String HISTORY = "SELECT"
        + " COUNT(*),"
        + " COALESCE(SUM(l.status = 'ACTIVE'), 0),"
        + " COALESCE(MAX(l.status = 'WRITTEN_OFF'), 0),"
        + " COALESCE((SELECT MAX(s.days_past_due) FROM delinquency_snapshot s"
        + "   JOIN loan d ON d.id = s.loan_id WHERE d.customer_id = ?), 0),"
        + " COALESCE((SELECT SUM(m.regular) FROM (SELECT MIN(i.principal + i.interest) AS regular"
        + "   FROM instalment i JOIN loan a ON a.id = i.loan_id"
        + "   WHERE a.customer_id = ? AND a.status = 'ACTIVE' GROUP BY i.loan_id) m), 0)"
        + " FROM loan l WHERE l.customer_id = ?";

    private final SqliteDatabase database;

    /**
     * Creates the lookup.
     *
     * @param database the database to read
     * @throws NullPointerException if the database is null
     */
    public SqliteBorrowerHistory(final SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "database is required");
    }

    @Override
    public BorrowerHistory historyOf(final String customerId) {
        Objects.requireNonNull(customerId, "customer id is required");
        try {
            return database.read(connection -> historyOf(connection, customerId));
        } catch (SQLException e) {
            throw new PersistenceException("could not read the history of customer " + customerId, e);
        }
    }

    private static BorrowerHistory historyOf(final Connection connection, final String customerId)
        throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(HISTORY)) {
            select.setString(1, customerId);
            select.setString(2, customerId);
            select.setString(3, customerId);
            try (ResultSet row = select.executeQuery()) {
                if (!row.next()) {
                    throw new PersistenceException("no history row for customer " + customerId);
                }
                return new BorrowerHistory(Paisa.toMoney(row.getLong(5)), row.getInt(2),
                    row.getInt(1), row.getInt(4), row.getInt(3) == 1);
            }
        }
    }
}
