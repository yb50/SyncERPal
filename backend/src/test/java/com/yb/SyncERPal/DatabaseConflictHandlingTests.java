package com.yb.SyncERPal;

import com.yb.SyncERPal.controller.ItemController;
import com.yb.SyncERPal.exception.GlobalExceptionHandler;
import com.yb.SyncERPal.model.Item;
import com.yb.SyncERPal.repository.*;
import com.yb.SyncERPal.service.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DatabaseConflictHandlingTests {

    private MockMvc mockMvc;
    private ItemService itemService;

    @BeforeEach
    void setUp() {
        itemService = mock(ItemService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(new ItemController(itemService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void duplicateKeyReturnsConflict() throws Exception {
        when(itemService.getAllItems()).thenThrow(
                new DuplicateKeyException("Internal database details")
        );

        mockMvc.perform(get("/items"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "A record with the same unique identifier already exists."
                ));
    }

    @Test
    void wrappedSqlUniquenessViolationReturnsConflict()
            throws Exception {

        SQLException sqlException =
                new SQLException("Duplicate record", "23505");

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Database constraint failed",
                        sqlException
                );

        when(itemService.getAllItems()).thenThrow(exception);

        mockMvc.perform(get("/items"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "A record with the same unique identifier already exists."
                ));
    }

    @Test
    void otherIntegrityViolationReturnsInternalServerError()
            throws Exception {

        SQLException sqlException =
                new SQLException("Null constraint failed", "23502");

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Database constraint failed",
                        sqlException
                );

        when(itemService.getAllItems()).thenThrow(exception);

        mockMvc.perform(get("/items"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(
                        "An unexpected error ocurred."
                ));
    }

    @Test
    void csvImportPreservesDatabaseIntegrityException() {
        ItemRepository itemRepository =
                mock(ItemRepository.class);

        ItemService realItemService = new ItemService(
                itemRepository,
                mock(StockMovementRepository.class),
                mock(AuditLogService.class),
                mock(AppUserService.class),
                mock(InventoryBalanceRepository.class),
                mock(StockTransferRepository.class)
        );

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Database constraint failed"
                );

        when(itemRepository.save(any(Item.class)))
                .thenThrow(exception);

        String csv = """
                sku,name,lowStockThreshold
                TEST-SKU,Test Item,5
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "items.csv",
                "text/csv",
                csv.getBytes(StandardCharsets.UTF_8)
        );

        DataIntegrityViolationException thrown = assertThrows(
                DataIntegrityViolationException.class,
                () -> realItemService.importItemsFromCsv(file, "admin")
        );

        assertSame(exception, thrown);
    }
}