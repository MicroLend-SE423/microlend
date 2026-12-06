package pk.edu.giki.microlend.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.products.BulletProduct;
import pk.edu.giki.microlend.products.FlatRateProduct;
import pk.edu.giki.microlend.products.ProductCatalogue;
import pk.edu.giki.microlend.products.ReducingBalanceProduct;

/**
 * Tests for {@link DemoData}: one product of each kind (BR-11) for the demonstration
 * database, written once however many times it is run.
 */
class DemoDataTest {

    @TempDir
    private Path dir;

    @Test
    @DisplayName("seeding adds one product of each kind, and seeding again changes nothing")
    void seedsEachProductOnce() {
        final SqliteDatabase database = new SqliteDatabase("jdbc:sqlite:" + dir.resolve("demo.db"));

        assertEquals(3, DemoData.seedProducts(database));
        assertEquals(0, DemoData.seedProducts(database));

        final ProductCatalogue catalogue = new SqliteProductCatalogue(database);
        assertInstanceOf(FlatRateProduct.class, catalogue.find("FLAT-18").orElseThrow());
        assertInstanceOf(ReducingBalanceProduct.class, catalogue.find("RB-24").orElseThrow());
        assertInstanceOf(BulletProduct.class, catalogue.find("BUL-20").orElseThrow());
        assertEquals(1800, catalogue.find("FLAT-18").orElseThrow().annualRateBp());
    }
}
