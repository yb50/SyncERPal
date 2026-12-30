package com.yb.SyncERPal;

import com.yb.SyncERPal.model.*;
import com.yb.SyncERPal.repository.InventoryBalanceRepository;
import com.yb.SyncERPal.service.*;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:stock_adjustment_tests",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class StockAdjustmentTests {

    @Autowired
    private AppUserService appUserService;

    @Autowired
    private ItemService itemService;

    @Autowired
    private InventoryLocationService inventoryLocationService;

    @Autowired
    private StockMovementService stockMovementService;

    @Autowired
    private StockTransferService stockTransferService;

    @Autowired
    private InventoryBalanceRepository inventoryBalanceRepository;

    @Autowired
    private AuditLogService auditLogService;

    private final String username = "adjustment-admin";

    private Long itemId;
    private Long firstLocationId;
    private Long secondLocationId;

    @BeforeAll
    void createAdmin() {
        CreateUserRequest request = new CreateUserRequest();

        request.setUsername(username);
        request.setPassword(UUID.randomUUID().toString());
        request.setRole(UserRole.ADMIN);

        appUserService.createUser(request, "system");
    }

    @BeforeEach
    void prepareTestData() {
        Item item = new Item();

        item.setName("Adjustment test item");
        item.setSku("TEST-" + UUID.randomUUID());
        item.setLowStockThreshold(0);

        itemId = itemService.createItem(item, username).getId();

        firstLocationId = createLocation("First warehouse");
        secondLocationId = createLocation("Second warehouse");

        createMovement(firstLocationId, StockMovementType.IN, 15);
        createMovement(secondLocationId, StockMovementType.IN, 20);
    }

    private Long createLocation(String name) {
        InventoryLocation location = new InventoryLocation(
                "WH-" + UUID.randomUUID(),
                name
        );

        return inventoryLocationService
                .createLocation(location, username)
                .getId();
    }

    private StockMovement createMovement(
            Long locationId,
            StockMovementType type,
            Integer quantity
    ) {
        StockMovement movement = new StockMovement();

        movement.setItemId(itemId);
        movement.setLocationId(locationId);
        movement.setType(type);
        movement.setQuantity(quantity);

        return stockMovementService.createStockMovement(
                movement,
                username
        );
    }

    private Integer getLocationQuantity(Long locationId) {
        return inventoryBalanceRepository
                .findByItemIdAndLocationId(itemId, locationId)
                .getQuantity();
    }

    @Test
    void adjustmentToZeroPreservesOtherLocationStock() {
        int auditCount = auditLogService.getAllAuditLogs().size();

        StockMovement adjustment = createMovement(
                firstLocationId,
                StockMovementType.ADJUSTMENT,
                0
        );

        assertEquals(0, getLocationQuantity(firstLocationId));
        assertEquals(20, getLocationQuantity(secondLocationId));
        assertEquals(20, itemService.getItem(itemId).getQuantity());

        assertEquals(0, adjustment.getQuantity());
        assertEquals(StockMovementType.ADJUSTMENT, adjustment.getType());

        assertEquals(
                3,
                stockMovementService.getStockMovementsByItemId(itemId).size()
        );

        assertEquals(
                auditCount + 1,
                auditLogService.getAllAuditLogs().size()
        );

        assertTrue(
                auditLogService.getAllAuditLogs().stream()
                        .anyMatch(log ->
                                "STOCK_MOVEMENT".equals(log.getEntityType())
                                        && adjustment.getId().equals(log.getEntityId())
                                        && "CREATE_STOCK_MOVEMENT".equals(log.getAction())
                        )
        );
    }

    @Test
    void positiveAdjustmentStillWorks() {
        createMovement(
                firstLocationId,
                StockMovementType.ADJUSTMENT,
                5
        );

        assertEquals(5, getLocationQuantity(firstLocationId));
        assertEquals(20, getLocationQuantity(secondLocationId));
        assertEquals(25, itemService.getItem(itemId).getQuantity());
    }

    @ParameterizedTest
    @CsvSource(
            value = {
                    "IN, 0",
                    "OUT, 0",
                    "IN, -1",
                    "OUT, -1",
                    "ADJUSTMENT, -1",
                    "IN, NULL",
                    "OUT, NULL",
                    "ADJUSTMENT, NULL"
            },
            nullValues = "NULL"
    )
    void invalidMovementQuantityIsRejected(
            StockMovementType type,
            Integer quantity
    ) {
        int auditCount = auditLogService.getAllAuditLogs().size();

        assertThrows(
                IllegalArgumentException.class,
                () -> createMovement(firstLocationId, type, quantity)
        );

        assertEquals(15, getLocationQuantity(firstLocationId));
        assertEquals(20, getLocationQuantity(secondLocationId));
        assertEquals(35, itemService.getItem(itemId).getQuantity());

        assertEquals(
                2,
                stockMovementService.getStockMovementsByItemId(itemId).size()
        );

        assertEquals(
                auditCount,
                auditLogService.getAllAuditLogs().size()
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void invalidTransferQuantityIsRejected(Integer quantity) {
        int auditCount = auditLogService.getAllAuditLogs().size();
        int transferCount = stockTransferService.getAllStockTransfers().size();

        StockTransferRequest request = new StockTransferRequest();

        request.setItemId(itemId);
        request.setFromLocationId(firstLocationId);
        request.setToLocationId(secondLocationId);
        request.setQuantity(quantity);

        assertThrows(
                IllegalArgumentException.class,
                () -> stockTransferService.transferStock(request, username)
        );

        assertEquals(15, getLocationQuantity(firstLocationId));
        assertEquals(20, getLocationQuantity(secondLocationId));
        assertEquals(35, itemService.getItem(itemId).getQuantity());

        assertEquals(
                transferCount,
                stockTransferService.getAllStockTransfers().size()
        );

        assertEquals(
                auditCount,
                auditLogService.getAllAuditLogs().size()
        );
    }
}