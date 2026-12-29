package com.yb.SyncERPal;

import com.yb.SyncERPal.model.*;
import com.yb.SyncERPal.repository.*;
import com.yb.SyncERPal.service.*;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.IllegalTransactionStateException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:transaction_atomicity_tests",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TransactionAtomicityTests {

    @Autowired
    private AppUserService appUserService;

    @Autowired
    private ItemService itemService;

    @Autowired
    private InventoryLocationService inventoryLocationService;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private InventoryLocationRepository inventoryLocationRepository;

    @MockitoSpyBean
    private AuditLogRepository auditLogRepository;

    private final String username = "atomicity-admin";

    @BeforeAll
    void createAdmin() {
        CreateUserRequest request = new CreateUserRequest();

        request.setUsername(username);
        request.setPassword(UUID.randomUUID().toString());
        request.setRole(UserRole.ADMIN);

        appUserService.createUser(request, "system");
    }

    private Item newItem(String sku) {
        Item item = new Item();

        item.setName("Test item");
        item.setSku(sku);
        item.setLowStockThreshold(0);

        return item;
    }

    private void simulateAuditLogFailure() {
        doThrow(new IllegalStateException("Simulated audit failure"))
                .when(auditLogRepository)
                .save(any(AuditLog.class));
    }

    private boolean hasAuditLog(String action, Long entityId) {
        for (AuditLog log : auditLogRepository.findAll()) {
            if (action.equals(log.getAction())
                    && entityId.equals(log.getEntityId())) {
                return true;
            }
        }

        return false;
    }

    @Test
    void successfulCatalogCreationPersistsAuditLogs() {
        Item item = itemService.createItem(
                newItem("SUCCESS-SKU"),
                username
        );

        InventoryLocation location =
                inventoryLocationService.createLocation(
                        new InventoryLocation("SUCCESS-LOC", "Test location"),
                        username
                );

        assertTrue(itemRepository.existsBySku("SUCCESS-SKU"));
        assertTrue(inventoryLocationRepository.existsByCode("SUCCESS-LOC"));

        assertTrue(hasAuditLog("CREATE_ITEM", item.getId()));
        assertTrue(hasAuditLog("CREATE_LOCATION", location.getId()));
    }

    @Test
    void itemCreationRollsBackWhenAuditFails() {
        int auditCountBefore = auditLogRepository.findAll().size();

        simulateAuditLogFailure();

        InvalidDataAccessApiUsageException exception = assertThrows(
                InvalidDataAccessApiUsageException.class,
                () -> itemService.createItem(
                        newItem("ROLLBACK-SKU"),
                        username
                )
        );

        Throwable cause = exception.getMostSpecificCause();

        assertInstanceOf(IllegalStateException.class, cause);
        assertEquals("Simulated audit failure", cause.getMessage());
        assertFalse(itemRepository.existsBySku("ROLLBACK-SKU"));
        assertEquals(auditCountBefore, auditLogRepository.findAll().size());
    }

    @Test
    void locationCreationRollsBackWhenAuditFails() {
        int auditCountBefore = auditLogRepository.findAll().size();

        simulateAuditLogFailure();

        InvalidDataAccessApiUsageException exception = assertThrows(
                InvalidDataAccessApiUsageException.class,
                () -> inventoryLocationService.createLocation(
                        new InventoryLocation("ROLLBACK-LOC", "Test location"),
                        username
                )
        );

        Throwable cause = exception.getMostSpecificCause();

        assertInstanceOf(IllegalStateException.class, cause);
        assertEquals("Simulated audit failure", cause.getMessage());
        assertFalse(inventoryLocationRepository.existsByCode("ROLLBACK-LOC"));
        assertEquals(auditCountBefore, auditLogRepository.findAll().size());
    }

    @Test
    void auditLogCreationRequiresExistingTransaction() {
        int auditCountBefore = auditLogRepository.findAll().size();

        assertThrows(
                IllegalTransactionStateException.class,
                () -> auditLogService.createAuditLog(
                        "TEST", "ITEM", 1L, "Test audit log"
                )
        );

        assertThrows(
                IllegalTransactionStateException.class,
                () -> auditLogService.createAuditLog(
                        "TEST", "ITEM", 1L, "Test audit log", username
                )
        );

        assertEquals(auditCountBefore, auditLogRepository.findAll().size());
    }
}