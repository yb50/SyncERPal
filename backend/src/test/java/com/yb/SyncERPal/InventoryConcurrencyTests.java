package com.yb.SyncERPal;

import com.yb.SyncERPal.model.*;
import com.yb.SyncERPal.repository.InventoryBalanceRepository;
import com.yb.SyncERPal.service.*;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.TestInstance;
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
    private InventoryBalanceRepository inventoryBalanceRepository;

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
}