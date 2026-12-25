package com.yb.SyncERPal;

import com.yb.SyncERPal.model.*;
import com.yb.SyncERPal.repository.InventoryLocationRepository;
import com.yb.SyncERPal.repository.InventoryBalanceRepository;
import com.yb.SyncERPal.service.*;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:inventory_concurrency_tests;LOCK_TIMEOUT=10000",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class InventoryConcurrencyTests {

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
    private InventoryLocationRepository inventoryLocationRepository;

    @Autowired
    private InventoryBalanceRepository inventoryBalanceRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private AuditLogService auditLogService;

    private final String username = "concurrency-admin";

    private Long itemId;
    private Long locationId;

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

        item.setName("Concurrency test item");
        item.setSku("TEST-" + UUID.randomUUID());
        item.setLowStockThreshold(0);

        itemId = itemService.createItem(item, username).getId();

        InventoryLocation location = new InventoryLocation(
                "WH-" + UUID.randomUUID(),
                "Test warehouse"
        );

        locationId = inventoryLocationService
                .createLocation(location, username)
                .getId();
    }

    private StockMovement createMovement(
            Long itemId,
            Long locationId,
            StockMovementType type,
            int quantity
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

    @RepeatedTest(5)
    void concurrentReceiptsAtSameLocationPreserveStock()
            throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CyclicBarrier barrier = new CyclicBarrier(2);

        try {
            Future<StockMovement> firstReceipt = executor.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);

                return createMovement(
                        itemId,
                        locationId,
                        StockMovementType.IN,
                        5
                );
            });

            Future<StockMovement> secondReceipt = executor.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);

                return createMovement(
                        itemId,
                        locationId,
                        StockMovementType.IN,
                        7
                );
            });

            StockMovement first = firstReceipt.get(20, TimeUnit.SECONDS);
            StockMovement second = secondReceipt.get(20, TimeUnit.SECONDS);

            List<InventoryBalance> balances =
                    inventoryBalanceRepository.findByItemId(itemId);

            assertEquals(1, balances.size());
            assertEquals(locationId, balances.get(0).getLocationId());
            assertEquals(12, balances.get(0).getQuantity());
            assertEquals(12, itemService.getItem(itemId).getQuantity());

            assertEquals(
                    2,
                    stockMovementService
                            .getStockMovementsByItemId(itemId)
                            .size()
            );

            assertNotEquals(first.getId(), second.getId());

        } finally {
            executor.shutdownNow();
        }
    }

    @RepeatedTest(5)
    void concurrentReceiptsAtDifferentLocationsPreserveTotalStock()
            throws Exception {

        InventoryLocation secondLocation = new InventoryLocation(
                "WH-" + UUID.randomUUID(),
                "Second test warehouse"
        );

        Long secondLocationId = inventoryLocationService
                .createLocation(secondLocation, username)
                .getId();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);

        try {
            Future<StockMovement> firstReceipt = executor.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);

                return createMovement(
                        itemId,
                        locationId,
                        StockMovementType.IN,
                        5
                );
            });

            Future<StockMovement> secondReceipt = executor.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);

                return createMovement(
                        itemId,
                        secondLocationId,
                        StockMovementType.IN,
                        7
                );
            });

            StockMovement first = firstReceipt.get(20, TimeUnit.SECONDS);
            StockMovement second = secondReceipt.get(20, TimeUnit.SECONDS);

            List<InventoryBalance> balances =
                    inventoryBalanceRepository.findByItemId(itemId);

            assertEquals(2, balances.size());

            InventoryBalance firstBalance =
                    inventoryBalanceRepository.findByItemIdAndLocationId(
                            itemId, locationId
                    );

            InventoryBalance secondBalance =
                    inventoryBalanceRepository.findByItemIdAndLocationId(
                            itemId, secondLocationId
                    );

            assertNotNull(firstBalance);
            assertNotNull(secondBalance);

            assertEquals(5, firstBalance.getQuantity());
            assertEquals(7, secondBalance.getQuantity());
            assertEquals(12, itemService.getItem(itemId).getQuantity());

            assertEquals(
                    2,
                    stockMovementService
                            .getStockMovementsByItemId(itemId)
                            .size()
            );

            assertNotEquals(first.getId(), second.getId());

        } finally {
            executor.shutdownNow();
        }
    }

    @RepeatedTest(5)
    void concurrentWithdrawalsCannotProduceNegativeStock()
            throws Exception {

        createMovement(itemId, locationId, StockMovementType.IN, 10);

        int auditLogCountBefore = auditLogService.getAllAuditLogs().size();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);

        try {
            Callable<Boolean> withdrawal = () -> {
                barrier.await(5, TimeUnit.SECONDS);

                try {
                    createMovement(
                            itemId,
                            locationId,
                            StockMovementType.OUT,
                            7
                    );

                    return true;

                } catch (IllegalArgumentException e) {
                    assertEquals(
                            "Location quantity cannot go below 0.",
                            e.getMessage()
                    );

                    return false;
                }
            };

            Future<Boolean> firstWithdrawal = executor.submit(withdrawal);
            Future<Boolean> secondWithdrawal = executor.submit(withdrawal);

            boolean firstSucceeded =
                    firstWithdrawal.get(20, TimeUnit.SECONDS);

            boolean secondSucceeded =
                    secondWithdrawal.get(20, TimeUnit.SECONDS);

            assertTrue(firstSucceeded != secondSucceeded);

            InventoryBalance balance =
                    inventoryBalanceRepository.findByItemIdAndLocationId(
                            itemId, locationId
                    );

            assertNotNull(balance);
            assertEquals(3, balance.getQuantity());
            assertEquals(3, itemService.getItem(itemId).getQuantity());

            assertEquals(
                    2,
                    stockMovementService
                            .getStockMovementsByItemId(itemId)
                            .size()
            );

            assertEquals(
                    auditLogCountBefore + 1,
                    auditLogService.getAllAuditLogs().size()
            );

        } finally {
            executor.shutdownNow();
        }
    }

    private StockTransferRequest createTransferRequest(
            Long itemId,
            Long fromLocationId,
            Long toLocationId,
            int quantity
    ) {
        StockTransferRequest request = new StockTransferRequest();

        request.setItemId(itemId);
        request.setFromLocationId(fromLocationId);
        request.setToLocationId(toLocationId);
        request.setQuantity(quantity);

        return request;
    }

    private void executeConcurrentTransfers(
            StockTransferRequest firstRequest,
            StockTransferRequest secondRequest
    ) throws Exception {

        int transferCountBefore =
                stockTransferService.getAllStockTransfers().size();

        int auditLogCountBefore =
                auditLogService.getAllAuditLogs().size();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);

        try {
            Future<StockTransfer> firstTransfer = executor.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);

                return stockTransferService.transferStock(
                        firstRequest, username
                );
            });

            Future<StockTransfer> secondTransfer = executor.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);

                return stockTransferService.transferStock(
                        secondRequest, username
                );
            });

            StockTransfer first = firstTransfer.get(20, TimeUnit.SECONDS);
            StockTransfer second = secondTransfer.get(20, TimeUnit.SECONDS);

            assertNotEquals(first.getId(), second.getId());

            assertEquals(
                    transferCountBefore + 2,
                    stockTransferService.getAllStockTransfers().size()
            );

            assertEquals(
                    auditLogCountBefore + 2,
                    auditLogService.getAllAuditLogs().size()
            );

        } finally {
            executor.shutdownNow();
        }
    }

    private void assertBalance(
            Long itemId,
            Long locationId,
            int expectedQuantity
    ) {
        InventoryBalance balance =
                inventoryBalanceRepository.findByItemIdAndLocationId(
                        itemId, locationId
                );

        assertNotNull(balance);
        assertEquals(expectedQuantity, balance.getQuantity());
    }

    @RepeatedTest(5)
    void concurrentTransfersPreserveStock() throws Exception {

        InventoryLocation secondLocation = new InventoryLocation(
                "WH-" + UUID.randomUUID(),
                "Second test warehouse"
        );

        Long secondLocationId = inventoryLocationService
                .createLocation(secondLocation, username)
                .getId();

        createMovement(itemId, locationId, StockMovementType.IN, 10);

        StockTransferRequest firstRequest = createTransferRequest(
                itemId, locationId, secondLocationId, 4
        );

        StockTransferRequest secondRequest = createTransferRequest(
                itemId, locationId, secondLocationId, 3
        );

        executeConcurrentTransfers(firstRequest, secondRequest);

        assertBalance(itemId, locationId, 3);
        assertBalance(itemId, secondLocationId, 7);

        assertEquals(2, inventoryBalanceRepository.findByItemId(itemId).size());
        assertEquals(10, itemService.getItem(itemId).getQuantity());
    }

    @RepeatedTest(5)
    void oppositeTransfersPreserveStock() throws Exception {

        InventoryLocation secondLocation = new InventoryLocation(
                "WH-" + UUID.randomUUID(),
                "Second test warehouse"
        );

        Long secondLocationId = inventoryLocationService
                .createLocation(secondLocation, username)
                .getId();

        Item secondItem = new Item();
        secondItem.setName("Second test item");
        secondItem.setSku("TEST-" + UUID.randomUUID());
        secondItem.setLowStockThreshold(0);

        Long secondItemId = itemService
                .createItem(secondItem, username)
                .getId();

        createMovement(itemId, locationId, StockMovementType.IN, 10);

        createMovement(
                secondItemId, secondLocationId, StockMovementType.IN, 8
        );

        StockTransferRequest firstRequest = createTransferRequest(
                itemId, locationId, secondLocationId, 4
        );

        StockTransferRequest secondRequest = createTransferRequest(
                secondItemId, secondLocationId, locationId, 3
        );

        executeConcurrentTransfers(firstRequest, secondRequest);

        assertBalance(itemId, locationId, 6);
        assertBalance(itemId, secondLocationId, 4);

        assertBalance(secondItemId, locationId, 3);
        assertBalance(secondItemId, secondLocationId, 5);

        assertEquals(2, inventoryBalanceRepository.findByItemId(itemId).size());
        assertEquals(2, inventoryBalanceRepository.findByItemId(secondItemId).size());

        assertEquals(10, itemService.getItem(itemId).getQuantity());
        assertEquals(8, itemService.getItem(secondItemId).getQuantity());
    }

    private void executeConcurrentActions(
            Runnable firstAction,
            Runnable secondAction
    ) throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrier = new CyclicBarrier(2);

        try {
            Future<?> first = executor.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);

                firstAction.run();

                return null;
            });

            Future<?> second = executor.submit(() -> {
                barrier.await(5, TimeUnit.SECONDS);

                secondAction.run();

                return null;
            });

            first.get(20, TimeUnit.SECONDS);
            second.get(20, TimeUnit.SECONDS);

        } finally {
            executor.shutdownNow();
        }
    }

    private void assertReceiptSucceeded() {
        assertBalance(itemId, locationId, 5);

        assertEquals(5, itemService.getItem(itemId).getQuantity());
        assertEquals(1, inventoryBalanceRepository.findByItemId(itemId).size());

        assertEquals(
                1,
                stockMovementService
                        .getStockMovementsByItemId(itemId)
                        .size()
        );
    }

    private void assertNoReceipt() {
        assertTrue(
                inventoryBalanceRepository.findByItemId(itemId).isEmpty()
        );

        assertTrue(
                stockMovementService
                        .getStockMovementsByItemId(itemId)
                        .isEmpty()
        );
    }

    private void receiveOrRejectIfDeleted(String expectedMessage) {
        try {
            createMovement(itemId, locationId, StockMovementType.IN, 5);

        } catch (IllegalArgumentException e) {
            assertEquals(expectedMessage, e.getMessage());
        }
    }

    @RepeatedTest(5)
    void concurrentItemEditPreservesStock() throws Exception {

        Item editedItem = itemService.getItem(itemId);

        editedItem.setName("Updated item");
        editedItem.setLowStockThreshold(2);

        executeConcurrentActions(
                () -> assertNotNull(
                        itemService.updateItem(itemId, editedItem, username)
                ),
                () -> createMovement(
                        itemId, locationId, StockMovementType.IN, 5
                )
        );

        Item savedItem = itemService.getItem(itemId);

        assertEquals("Updated item", savedItem.getName());
        assertEquals(2, savedItem.getLowStockThreshold());

        assertReceiptSucceeded();
    }

    @RepeatedTest(5)
    void concurrentLocationEditPreservesStock() throws Exception {

        InventoryLocation editedLocation =
                inventoryLocationRepository.findById(locationId);

        editedLocation.setName("Updated warehouse");

        executeConcurrentActions(
                () -> assertNotNull(
                        inventoryLocationService.updateLocation(
                                locationId, editedLocation, username
                        )
                ),
                () -> createMovement(
                        itemId, locationId, StockMovementType.IN, 5
                )
        );

        InventoryLocation savedLocation =
                inventoryLocationRepository.findById(locationId);

        assertEquals("Updated warehouse", savedLocation.getName());

        assertReceiptSucceeded();
    }

    @RepeatedTest(5)
    void concurrentItemDeletionPreventsOrphans() throws Exception {

        int auditLogCountBefore =
                auditLogService.getAllAuditLogs().size();

        executeConcurrentActions(
                () -> {
                    try {
                        assertNotNull(
                                itemService.deleteItem(itemId, username)
                        );

                    } catch (IllegalStateException e) {
                        assertEquals(
                                "Cannot delete item with stock movement history.",
                                e.getMessage()
                        );
                    }
                },
                () -> receiveOrRejectIfDeleted("Item does not exist.")
        );

        if (itemService.getItem(itemId) == null) {
            assertNoReceipt();
        } else {
            assertReceiptSucceeded();
        }

        assertEquals(
                auditLogCountBefore + 1,
                auditLogService.getAllAuditLogs().size()
        );
    }

    @RepeatedTest(5)
    void concurrentLocationDeletionPreventsOrphans() throws Exception {

        int auditLogCountBefore =
                auditLogService.getAllAuditLogs().size();

        executeConcurrentActions(
                () -> {
                    try {
                        assertNotNull(
                                inventoryLocationService.deleteLocation(
                                        locationId, username
                                )
                        );

                    } catch (IllegalStateException e) {
                        assertEquals(
                                "Cannot delete location with inventory balances.",
                                e.getMessage()
                        );
                    }
                },
                () -> receiveOrRejectIfDeleted("Location does not exist.")
        );

        if (inventoryLocationRepository.findById(locationId) == null) {
            assertNoReceipt();

            assertEquals(0, itemService.getItem(itemId).getQuantity());
        } else {
            assertReceiptSucceeded();
        }

        assertEquals(
                auditLogCountBefore + 1,
                auditLogService.getAllAuditLogs().size()
        );
    }

    private Long createSecondLocation() {
        InventoryLocation secondLocation = new InventoryLocation(
                "WH-" + UUID.randomUUID(),
                "Second test warehouse"
        );

        return inventoryLocationService
                .createLocation(secondLocation, username)
                .getId();
    }

    @Test
    void locationQuantityOverflowIsRejected() {

        createMovement(
                itemId, locationId,
                StockMovementType.IN, Integer.MAX_VALUE
        );

        int auditLogCountBefore =
                auditLogService.getAllAuditLogs().size();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> createMovement(
                        itemId, locationId, StockMovementType.IN, 1
                )
        );

        assertEquals(
                "Location quantity exceeds the maximum allowed value.",
                exception.getMessage()
        );

        assertBalance(itemId, locationId, Integer.MAX_VALUE);

        assertEquals(
                Integer.MAX_VALUE,
                itemService.getItem(itemId).getQuantity()
        );

        assertEquals(
                1,
                stockMovementService.getStockMovementsByItemId(itemId).size()
        );

        assertEquals(
                auditLogCountBefore,
                auditLogService.getAllAuditLogs().size()
        );
    }

    @Test
    void totalQuantityOverflowRollsBackNewBalance() {

        Long secondLocationId = createSecondLocation();

        createMovement(
                itemId, locationId,
                StockMovementType.IN, Integer.MAX_VALUE
        );

        int auditLogCountBefore =
                auditLogService.getAllAuditLogs().size();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> createMovement(
                        itemId, secondLocationId, StockMovementType.IN, 1
                )
        );

        assertEquals(
                "Total item quantity is outside the allowed range.",
                exception.getMessage()
        );

        assertBalance(itemId, locationId, Integer.MAX_VALUE);

        assertNull(
                inventoryBalanceRepository.findByItemIdAndLocationId(
                        itemId, secondLocationId
                )
        );

        assertEquals(
                Integer.MAX_VALUE,
                itemService.getItem(itemId).getQuantity()
        );

        assertEquals(
                1,
                stockMovementService.getStockMovementsByItemId(itemId).size()
        );

        assertEquals(
                auditLogCountBefore,
                auditLogService.getAllAuditLogs().size()
        );
    }

    @Test
    void failedTransferRollsBackNewDestinationBalance() {

        Long secondLocationId = createSecondLocation();

        createMovement(itemId, locationId, StockMovementType.IN, 5);

        int transferCountBefore =
                stockTransferService.getAllStockTransfers().size();

        int auditLogCountBefore =
                auditLogService.getAllAuditLogs().size();

        StockTransferRequest request = createTransferRequest(
                itemId, locationId, secondLocationId, 7
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> stockTransferService.transferStock(request, username)
        );

        assertEquals(
                "Source location quantity cannot go below 0.",
                exception.getMessage()
        );

        assertBalance(itemId, locationId, 5);

        assertNull(
                inventoryBalanceRepository.findByItemIdAndLocationId(
                        itemId, secondLocationId
                )
        );

        assertEquals(5, itemService.getItem(itemId).getQuantity());

        assertEquals(
                transferCountBefore,
                stockTransferService.getAllStockTransfers().size()
        );

        assertEquals(
                auditLogCountBefore,
                auditLogService.getAllAuditLogs().size()
        );
    }

    @Test
    void stockMovementAndAuditRollBackTogether() {

        int auditLogCountBefore =
                auditLogService.getAllAuditLogs().size();

        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status -> {

            createMovement(
                    itemId, locationId, StockMovementType.IN, 5
            );

            assertEquals(
                    1,
                    stockMovementService.getStockMovementsByItemId(itemId).size()
            );

            assertEquals(
                    auditLogCountBefore + 1,
                    auditLogService.getAllAuditLogs().size()
            );

            status.setRollbackOnly();
        });

        assertNoReceipt();

        assertEquals(0, itemService.getItem(itemId).getQuantity());

        assertEquals(
                auditLogCountBefore,
                auditLogService.getAllAuditLogs().size()
        );
    }
}