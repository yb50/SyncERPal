package com.yb.SyncERPal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:uniqueness_tests",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
class DatabaseUniquenessTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private void insertItem(String sku) {
        jdbcTemplate.update(
                "INSERT INTO item (sku, name, quantity, low_stock_threshold) VALUES (?, ?, ?, ?)",
                sku, "Test item", 0, 0
        );
    }

    private void insertLocation(String code) {
        jdbcTemplate.update(
                "INSERT INTO inventory_location (code, name) VALUES (?, ?)",
                code, "Test warehouse"
        );
    }

    private void insertUser(String username) {
        jdbcTemplate.update(
                "INSERT INTO app_user (username, password_hash, role) VALUES (?, ?, ?)",
                username, "test-placeholder", "WORKER"
        );
    }

    private void insertBalance(Long itemId, Long locationId) {
        jdbcTemplate.update(
                "INSERT INTO inventory_balance (item_id, location_id, quantity) VALUES (?, ?, ?)",
                itemId, locationId, 10
        );
    }

    @Test
    void duplicateSkuIsRejected() {
        insertItem("DUPLICATE-SKU");

        assertThrows(
                DuplicateKeyException.class,
                () -> insertItem("DUPLICATE-SKU")
        );
    }

    @Test
    void duplicateLocationCodeIsRejected() {
        insertLocation("DUPLICATE-LOCATION");

        assertThrows(
                DuplicateKeyException.class,
                () -> insertLocation("DUPLICATE-LOCATION")
        );
    }

    @Test
    void duplicateUsernameIsRejected() {
        insertUser("duplicate-user");

        assertThrows(
                DuplicateKeyException.class,
                () -> insertUser("duplicate-user")
        );
    }

    @Test
    void duplicateInventoryBalanceIsRejected() {
        insertItem("BALANCE-ITEM-1");
        insertItem("BALANCE-ITEM-2");

        insertLocation("BALANCE-LOCATION-1");
        insertLocation("BALANCE-LOCATION-2");

        Long itemId1 = jdbcTemplate.queryForObject(
                "SELECT id FROM item WHERE sku = ?",
                Long.class,
                "BALANCE-ITEM-1"
        );

        Long itemId2 = jdbcTemplate.queryForObject(
                "SELECT id FROM item WHERE sku = ?",
                Long.class,
                "BALANCE-ITEM-2"
        );

        Long locationId1 = jdbcTemplate.queryForObject(
                "SELECT id FROM inventory_location WHERE code = ?",
                Long.class,
                "BALANCE-LOCATION-1"
        );

        Long locationId2 = jdbcTemplate.queryForObject(
                "SELECT id FROM inventory_location WHERE code = ?",
                Long.class,
                "BALANCE-LOCATION-2"
        );

        insertBalance(itemId1, locationId1);
        insertBalance(itemId1, locationId2);
        insertBalance(itemId2, locationId1);

        assertThrows(
                DuplicateKeyException.class,
                () -> insertBalance(itemId1, locationId1)
        );
    }

    @Test
    void nullIdentifiersAreRejected() {
        insertItem("NULL-TEST-ITEM");
        insertLocation("NULL-TEST-LOCATION");

        Long itemId = jdbcTemplate.queryForObject(
                "SELECT id FROM item WHERE sku = ?",
                Long.class,
                "NULL-TEST-ITEM"
        );

        Long locationId = jdbcTemplate.queryForObject(
                "SELECT id FROM inventory_location WHERE code = ?",
                Long.class,
                "NULL-TEST-LOCATION"
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertItem(null)
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertLocation(null)
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertUser(null)
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertBalance(null, locationId)
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> insertBalance(itemId, null)
        );
    }
}