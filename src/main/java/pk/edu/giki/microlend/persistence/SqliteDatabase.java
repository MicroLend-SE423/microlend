package pk.edu.giki.microlend.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

/**
 * Opens connections to the local, file-based SQLite database.
 *
 * <p>SQLite leaves foreign keys off by default and the setting is per
 * connection, so every connection handed out has {@code PRAGMA foreign_keys = ON}
 * (M1 design section 3.7). The first connection also applies the schema
 * through {@link SchemaMigrator}. Every connection also gets a busy timeout of
 * {@link #BUSY_TIMEOUT_MILLIS}, so a writer that meets another writer's lock
 * waits instead of failing with {@code SQLITE_BUSY} (section 3.6); the
 * repositories open their own {@code BEGIN IMMEDIATE} transactions.</p>
 */
public final class SqliteDatabase {

    /** How long a connection waits for another writer's lock (section 3.6). */
    public static final int BUSY_TIMEOUT_MILLIS = 5000;

    private final String jdbcUrl;
    private final SchemaMigrator migrator = new SchemaMigrator();
    private volatile boolean migrated;

    /** The write transaction open on this thread, which nested work joins (DEF-022). */
    private final ThreadLocal<Connection> openTransaction = new ThreadLocal<>();

    /**
     * Work done on a connection.
     *
     * @param <T> what the work returns
     */
    @FunctionalInterface
    public interface Work<T> {

        /**
         * Does the work.
         *
         * @param connection the connection to use; the caller closes it, not the work
         * @return the result
         * @throws SQLException if a statement fails
         */
        T run(Connection connection) throws SQLException;
    }

    /**
     * Runs reading work: inside the write transaction open on this thread, if there is
     * one, so it sees that transaction's writes; otherwise on a connection of its own.
     *
     * @param work the work
     * @param <T> what the work returns
     * @return the work's result
     * @throws SQLException if the work fails
     */
    public <T> T read(final Work<T> work) throws SQLException {
        final Connection open = openTransaction.get();
        if (open != null) {
            return work.run(open);
        }
        try (Connection connection = connect()) {
            return work.run(connection);
        }
    }

    /**
     * Runs writing work in one {@code BEGIN IMMEDIATE} transaction (M1 section 3.6): the
     * write lock is taken before the first read, so another writer, in this process or
     * another, waits up to the busy timeout instead of interleaving. Work started while a
     * transaction is already open on this thread joins it, so a whole posting commits or
     * rolls back as one (DEF-022, DEF-011).
     *
     * @param work the work
     * @param <T> what the work returns
     * @return the work's result
     * @throws SQLException if the transaction cannot be opened or committed, or the work
     *     fails; nothing the work wrote is then kept
     */
    public <T> T write(final Work<T> work) throws SQLException {
        if (openTransaction.get() != null) {
            return work.run(openTransaction.get());
        }
        try (Connection connection = connect();
             Statement transaction = connection.createStatement()) {
            transaction.execute("BEGIN IMMEDIATE");
            openTransaction.set(connection);
            boolean committed = false;
            try {
                final T result = work.run(connection);
                transaction.execute("COMMIT");
                committed = true;
                return result;
            } finally {
                openTransaction.remove();
                if (!committed) {
                    rollback(transaction);
                }
            }
        }
    }

    private static void rollback(final Statement transaction) {
        try {
            transaction.execute("ROLLBACK");
        } catch (SQLException ignored) {
            // Closing the connection, which follows at once, rolls the transaction back,
            // and the failure that brought us here is the one worth reporting.
        }
    }

    /**
     * Creates a database handle; nothing is opened until {@link #connect()}.
     *
     * @param jdbcUrl a SQLite JDBC URL such as {@code jdbc:sqlite:microlend.db}
     * @throws NullPointerException if the URL is null
     */
    public SqliteDatabase(final String jdbcUrl) {
        this.jdbcUrl = Objects.requireNonNull(jdbcUrl, "JDBC URL is required");
    }

    /**
     * Opens a new connection with foreign keys enforced, applying the schema
     * on the first call.
     *
     * @return an open connection that the caller must close
     * @throws PersistenceException if the database cannot be opened or migrated
     */
    public Connection connect() {
        final Connection connection = open();
        try {
            ensureMigrated(connection);
            return connection;
        } catch (PersistenceException e) {
            closeQuietly(connection, e);
            throw e;
        }
    }

    private Connection open() {
        Connection connection = null;
        try {
            connection = DriverManager.getConnection(jdbcUrl);
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
                statement.execute("PRAGMA busy_timeout = " + BUSY_TIMEOUT_MILLIS);
            }
            return connection;
        } catch (SQLException e) {
            final PersistenceException failure =
                new PersistenceException("could not open the database at " + jdbcUrl, e);
            closeQuietly(connection, failure);
            throw failure;
        }
    }

    private void ensureMigrated(final Connection connection) {
        if (migrated) {
            return;
        }
        synchronized (this) {
            if (!migrated) {
                migrator.migrate(connection);
                useWriteAheadLog(connection);
                migrated = true;
            }
        }
    }

    /**
     * Switches the file to write-ahead logging (QR-01, DEF-033). A commit then appends to
     * one log instead of creating, syncing and deleting a rollback journal, and readers no
     * longer block the writer, so the end-of-day tasks hold the write lock for far less time.
     * The mode is stored in the file; an in-memory database keeps its own mode.
     */
    private void useWriteAheadLog(final Connection connection) {
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA journal_mode = WAL");
        } catch (SQLException e) {
            throw new PersistenceException("could not switch " + jdbcUrl
                + " to write-ahead logging", e);
        }
    }

    private static void closeQuietly(final Connection connection,
                                     final PersistenceException failure) {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException suppressed) {
            failure.addSuppressed(suppressed);
        }
    }
}
