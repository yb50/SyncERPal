package com.yb.SyncERPal;

import com.yb.SyncERPal.model.*;
import com.yb.SyncERPal.repository.*;
import com.yb.SyncERPal.service.*;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.IllegalTransactionStateException;

import java.nio.charset.StandardCharsets;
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

    @Autowired
    private AppUserRepository appUserRepository;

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

    private CreateUserRequest newUserRequest(String username, UserRole role) {
        CreateUserRequest request = new CreateUserRequest();

        request.setUsername(username);
        request.setPassword(UUID.randomUUID().toString());
        request.setRole(role);

        return request;
    }

    private MockMultipartFile createCsvFile(String content) {
        return new MockMultipartFile(
                "file",
                "items.csv",
                "text/csv",
                content.getBytes(StandardCharsets.UTF_8)
        );
    }

    private void simulateAuditLogFailure() {
        doThrow(new IllegalStateException("Simulated audit failure"))
                .when(auditLogRepository)
                .save(any(AuditLog.class));
    }

    private void assertAuditFailure(Executable operation) {
        int auditCountBefore = auditLogRepository.findAll().size();

        simulateAuditLogFailure();

        InvalidDataAccessApiUsageException exception = assertThrows(
                InvalidDataAccessApiUsageException.class,
                operation
        );

        Throwable cause = exception.getMostSpecificCause();

        assertInstanceOf(IllegalStateException.class, cause);
        assertEquals("Simulated audit failure", cause.getMessage());
        assertEquals(auditCountBefore, auditLogRepository.findAll().size());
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

    @Test
    void itemUpdateRollsBackWhenAuditFails() {
        Item original = itemService.createItem(
                newItem("UPDATE-ORIGINAL-SKU"),
                username
        );

        Item updated = newItem("UPDATE-NEW-SKU");
        updated.setName("Updated item");
        updated.setQuantity(0);
        updated.setLowStockThreshold(5);

        assertAuditFailure(
                () -> itemService.updateItem(
                        original.getId(), updated, username
                )
        );

        Item saved = itemRepository.findItem(original.getId());

        assertNotNull(saved);
        assertEquals("UPDATE-ORIGINAL-SKU", saved.getSku());
        assertEquals("Test item", saved.getName());
        assertEquals(0, saved.getLowStockThreshold());
        assertFalse(itemRepository.existsBySku("UPDATE-NEW-SKU"));
    }

    @Test
    void itemDeletionRollsBackWhenAuditFails() {
        Item original = itemService.createItem(
                newItem("DELETE-SKU"),
                username
        );

        assertAuditFailure(
                () -> itemService.deleteItem(original.getId(), username)
        );

        Item saved = itemRepository.findItem(original.getId());

        assertNotNull(saved);
        assertEquals("DELETE-SKU", saved.getSku());
    }

    @Test
    void locationUpdateRollsBackWhenAuditFails() {
        InventoryLocation original =
                inventoryLocationService.createLocation(
                        new InventoryLocation("UPDATE-OLD-LOC", "Original location"),
                        username
                );

        InventoryLocation updated =
                new InventoryLocation("UPDATE-NEW-LOC", "Updated location");

        assertAuditFailure(
                () -> inventoryLocationService.updateLocation(
                        original.getId(), updated, username
                )
        );

        InventoryLocation saved =
                inventoryLocationRepository.findById(original.getId());

        assertNotNull(saved);
        assertEquals("UPDATE-OLD-LOC", saved.getCode());
        assertEquals("Original location", saved.getName());
        assertFalse(inventoryLocationRepository.existsByCode("UPDATE-NEW-LOC"));
    }

    @Test
    void locationDeletionRollsBackWhenAuditFails() {
        InventoryLocation original =
                inventoryLocationService.createLocation(
                        new InventoryLocation("DELETE-LOC", "Test location"),
                        username
                );

        assertAuditFailure(
                () -> inventoryLocationService.deleteLocation(
                        original.getId(), username
                )
        );

        InventoryLocation saved =
                inventoryLocationRepository.findById(original.getId());

        assertNotNull(saved);
        assertEquals("DELETE-LOC", saved.getCode());
    }

    @Test
    void successfulUserManagementPersistsAuditLogs() {
        AppUser user = appUserService.createUser(
                newUserRequest("success-user", UserRole.WORKER),
                username
        );

        assertTrue(appUserRepository.existsByUsername("success-user"));
        assertTrue(hasAuditLog("CREATE_USER", user.getId()));

        appUserService.updateUserRole(
                user.getId(), UserRole.MANAGER, username
        );

        assertEquals(
                UserRole.MANAGER,
                appUserRepository.findById(user.getId()).getRole()
        );
        assertTrue(hasAuditLog("UPDATE_USER_ROLE", user.getId()));

        appUserService.deleteUser(user.getId(), username);

        assertNull(appUserRepository.findById(user.getId()));
        assertTrue(hasAuditLog("DELETE_USER", user.getId()));
    }

    @Test
    void userCreationRollsBackWhenAuditFails() {
        CreateUserRequest request =
                newUserRequest("rollback-user", UserRole.WORKER);

        assertAuditFailure(
                () -> appUserService.createUser(request, username)
        );

        assertFalse(appUserRepository.existsByUsername("rollback-user"));
    }

    @Test
    void userRoleUpdateRollsBackWhenAuditFails() {
        AppUser original = appUserService.createUser(
                newUserRequest("role-update-user", UserRole.WORKER),
                username
        );

        assertAuditFailure(
                () -> appUserService.updateUserRole(
                        original.getId(), UserRole.MANAGER, username
                )
        );

        AppUser saved = appUserRepository.findById(original.getId());

        assertNotNull(saved);
        assertEquals(UserRole.WORKER, saved.getRole());
    }

    @Test
    void userDeletionRollsBackWhenAuditFails() {
        AppUser original = appUserService.createUser(
                newUserRequest("delete-user", UserRole.WORKER),
                username
        );

        assertAuditFailure(
                () -> appUserService.deleteUser(original.getId(), username)
        );

        AppUser saved = appUserRepository.findById(original.getId());

        assertNotNull(saved);
        assertEquals("delete-user", saved.getUsername());
        assertEquals(UserRole.WORKER, saved.getRole());
    }

    @Test
    void successfulCsvImportPersistsItemsAndAuditLogs() {
        int auditCountBefore = auditLogRepository.findAll().size();

        MockMultipartFile file = createCsvFile("""
            sku,name,lowStockThreshold
            CSV-SUCCESS-1,First item,5
            CSV-SUCCESS-2,Second item,10
            CSV-SUCCESS-1,Duplicate item,5
            """);

        ItemImportResult result =
                itemService.importItemsFromCsv(file, username);

        assertEquals(2, result.getImportedCount());
        assertEquals(1, result.getSkippedCount());

        assertTrue(itemRepository.existsBySku("CSV-SUCCESS-1"));
        assertTrue(itemRepository.existsBySku("CSV-SUCCESS-2"));

        assertEquals(
                auditCountBefore + 2,
                auditLogRepository.findAll().size()
        );
    }

    @Test
    void csvImportRollsBackWhenLaterRowIsInvalid() {
        int auditCountBefore = auditLogRepository.findAll().size();

        MockMultipartFile file = createCsvFile("""
            sku,name,lowStockThreshold
            CSV-VALID-FIRST,Valid item,5
            CSV-INVALID-SECOND,Invalid item,not-a-number
            """);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> itemService.importItemsFromCsv(file, username)
        );

        assertTrue(
                exception.getMessage().contains(
                        "lowStockThreshold must be a number."
                )
        );

        verify(auditLogRepository).save(
                argThat(log -> log != null &&
                        "Created item: CSV-VALID-FIRST".equals(log.getMessage()))
        );

        assertFalse(itemRepository.existsBySku("CSV-VALID-FIRST"));
        assertFalse(itemRepository.existsBySku("CSV-INVALID-SECOND"));

        assertEquals(
                auditCountBefore,
                auditLogRepository.findAll().size()
        );
    }

    @Test
    void csvImportRollsBackWhenLaterAuditFails() {
        int auditCountBefore = auditLogRepository.findAll().size();

        MockMultipartFile file = createCsvFile("""
            sku,name,lowStockThreshold
            CSV-AUDIT-FIRST,First item,5
            CSV-AUDIT-SECOND,Second item,10
            """);

        doThrow(new DataIntegrityViolationException("Simulated audit failure"))
                .when(auditLogRepository)
                .save(argThat(log -> log != null &&
                        "Created item: CSV-AUDIT-SECOND".equals(log.getMessage())));

        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> itemService.importItemsFromCsv(file, username)
        );

        assertEquals("Simulated audit failure", exception.getMessage());

        verify(auditLogRepository).save(
                argThat(log -> log != null &&
                        "Created item: CSV-AUDIT-FIRST".equals(log.getMessage()))
        );

        assertFalse(itemRepository.existsBySku("CSV-AUDIT-FIRST"));
        assertFalse(itemRepository.existsBySku("CSV-AUDIT-SECOND"));

        assertEquals(
                auditCountBefore,
                auditLogRepository.findAll().size()
        );
    }
}