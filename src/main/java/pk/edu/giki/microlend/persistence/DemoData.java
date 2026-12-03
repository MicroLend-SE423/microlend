package pk.edu.giki.microlend.persistence;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Reference data for a demonstration database: one product of each kind (BR-11). The rates
 * and bands are illustrative; the business rules fix the product kinds, not their terms.
 */
public final class DemoData {

    private static final String PRODUCTS = "INSERT INTO loan_product (code, product_type,"
        + " annual_rate_bp, min_amount, max_amount, min_tenure_months, max_tenure_months) VALUES"
        + " ('FLAT-18', 'FLAT_RATE', 1800, 1000000, 50000000, 3, 24),"
        + " ('RB-24', 'REDUCING_BALANCE', 2400, 1000000, 100000000, 6, 36),"
        + " ('BUL-20', 'BULLET', 2000, 500000, 20000000, 3, 12)"
        + " ON CONFLICT (code) DO NOTHING";

    private DemoData() {
    }

    /**
     * Adds the demonstration products that are not already there.
     *
     * @param database the database to seed
     * @return how many products were added; 0 if all were present
     * @throws PersistenceException if the products cannot be written
     */
    public static int seedProducts(final SqliteDatabase database) {
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement()) {
            return statement.executeUpdate(PRODUCTS);
        } catch (SQLException e) {
            throw new PersistenceException("could not seed the demonstration products", e);
        }
    }
}
