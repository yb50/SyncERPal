package com.yb.SyncERPal.service;

import com.yb.SyncERPal.model.Item;
import com.yb.SyncERPal.model.ItemImportResult;
import com.yb.SyncERPal.model.PageResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import com.yb.SyncERPal.repository.InventoryBalanceRepository;
import com.yb.SyncERPal.repository.ItemRepository;
import com.yb.SyncERPal.repository.StockMovementRepository;
import com.yb.SyncERPal.repository.StockTransferRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ItemService {

    private static final Logger logger =
            LoggerFactory.getLogger(ItemService.class);

    private final ItemRepository itemRepository;
    private final StockMovementRepository stockMovementRepository;
    private final AuditLogService auditLogService;
    private final AppUserService appUserService;
    private final InventoryBalanceRepository inventoryBalanceRepository;
    private final StockTransferRepository stockTransferRepository;

    public ItemService(
            ItemRepository itemRepository,
            StockMovementRepository stockMovementRepository,
            AuditLogService auditLogService,
            AppUserService appUserService,
            InventoryBalanceRepository inventoryBalanceRepository,
            StockTransferRepository stockTransferRepository
    ) {
        this.itemRepository = itemRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.auditLogService = auditLogService;
        this.appUserService = appUserService;
        this.inventoryBalanceRepository = inventoryBalanceRepository;
        this.stockTransferRepository = stockTransferRepository;
    }

    public List<Item> getAllItems() {
        return itemRepository.findAll();
    }

    public Item getItem(Long id) {
        return itemRepository.findItem(id);
    }

    private void validateItem(Item item) {
        if (item.getName() == null || item.getName().isBlank()) {
            throw new IllegalArgumentException("Item name is required");
        }

        if (item.getSku() == null || item.getSku().isBlank()) {
            throw new IllegalArgumentException("Item SKU is required");
        }

        if (item.getQuantity() == null || item.getQuantity() < 0) {
            throw new IllegalArgumentException("Item quantity must be 0 or higher.");
        }

        if (item.getLowStockThreshold() == null || item.getLowStockThreshold() < 0) {
            throw new IllegalArgumentException("Low stock threshold must be 0 or higher.");
        }
    }

    @Transactional
    public Item createItem(Item item) {
        return createItem(item, "system");
    }

    @Transactional
    public Item createItem(Item item, String performedBy) {
        appUserService.requireManagerOrAdmin(performedBy);

        item.setQuantity(0);

        validateItem(item);

        if (itemRepository.existsBySku(item.getSku())) {
            throw new IllegalArgumentException("Item SKU already exists.");
        }

        Item savedItem = itemRepository.save(item);

        logger.info(
                "Item created: id={}, sku={}, by={}",
                savedItem.getId(),
                savedItem.getSku(),
                performedBy
        );

        auditLogService.createAuditLog(
                "CREATE_ITEM",
                "ITEM",
                savedItem.getId(),
                "Created item: " + savedItem.getSku(),
                performedBy
        );

        return savedItem;
    }

    @Transactional
    public Item updateItem(Long id, Item item, String performedBy)
    {
        appUserService.requireManagerOrAdmin(performedBy);

        validateItem(item);

        Item existingItem = itemRepository.findItemForUpdate(id);

        if (existingItem == null) {
            return null;
        }

        boolean skuChanged = !existingItem.getSku().equals(item.getSku());

        if (skuChanged && itemRepository.existsBySku(item.getSku())) {
            throw new IllegalArgumentException("Item SKU already exists.");
        }

        Item updatedItem = itemRepository.updateItem(id, item);

        logger.info(
                "Item updated: id={}, sku={}, by={}",
                updatedItem.getId(),
                updatedItem.getSku(),
                performedBy
        );

        auditLogService.createAuditLog(
                "UPDATE_ITEM",
                "ITEM",
                updatedItem.getId(),
                "Updated item: " + updatedItem.getSku(),
                performedBy
        );

        return updatedItem;
    }

    @Transactional
    public Item deleteItem(Long id, String performedBy) {
        appUserService.requireManagerOrAdmin(performedBy);

        Item existingItem = itemRepository.findItemForUpdate(id);

        if (existingItem == null) {
            return null;
        }

        if (stockMovementRepository.existsByItemId(id)) {
            throw new IllegalStateException("Cannot delete item with stock movement history.");
        }

        if (inventoryBalanceRepository.existsByItemId(id)) {
            throw new IllegalStateException("Cannot delete item with inventory balances.");
        }

        if (stockTransferRepository.existsByItemId(id)) {
            throw new IllegalStateException("Cannot delete item with inventory balances.");
        }

        Item deletedItem = itemRepository.deleteItem(id);

        logger.info(
                "Item deleted: id={}, sku={}, by={}",
                deletedItem.getId(),
                deletedItem.getSku(),
                performedBy
        );

        auditLogService.createAuditLog(
                "DELETE_ITEM",
                "ITEM",
                deletedItem.getId(),
                "Deleted item: " + deletedItem.getSku(),
                performedBy
        );

        return deletedItem;
    }

    public String exportItemsAsCsv() {
        List<Item> items = itemRepository.findAll();

        StringBuilder csv = new StringBuilder();

        csv.append("id,sku,name,quantity,lowStockThreshold,createdAt,updatedAt\n");

        for (Item item : items) {
            csv.append(item.getId()).append(",");
            csv.append(escapeCsv(item.getSku())).append(",");
            csv.append(escapeCsv(item.getName())).append(",");
            csv.append(item.getQuantity()).append(",");
            csv.append(item.getLowStockThreshold()).append(",");
            csv.append(item.getCreatedAt()).append(",");
            csv.append(item.getUpdatedAt()).append("\n");
        }

        return csv.toString();
    }

    public String exportLowStockItemsAsCsv() {
        StringBuilder csv = new StringBuilder();

        csv.append("id,sku,name,quantity,lowStockThreshold,status,createdAt,updatedAt\n");

        for (Item item : getAllItems()) {
            boolean isOutOfStock = item.getQuantity() == 0;
            boolean isLowStock =
                    item.getQuantity() > 0 &&
                            item.getQuantity() <= item.getLowStockThreshold();

            if (!isOutOfStock && !isLowStock) {
                continue;
            }

            String status = isOutOfStock ? "Out of stock" : "Low stock";

            csv.append(item.getId()).append(",");
            csv.append(escapeCsv(item.getSku())).append(",");
            csv.append(escapeCsv(item.getName())).append(",");
            csv.append(item.getQuantity()).append(",");
            csv.append(item.getLowStockThreshold()).append(",");
            csv.append(escapeCsv(status)).append(",");
            csv.append(item.getCreatedAt()).append(",");
            csv.append(item.getUpdatedAt()).append("\n");
        }

        return csv.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }

        String escapedValue = value.replace("\"", "\"\"");

        if (escapedValue.contains(",") || escapedValue.contains("\"") || escapedValue.contains("\n")) {
            return "\"" + escapedValue + "\"";
        }

        return escapedValue;
    }

    @Transactional
    public ItemImportResult importItemsFromCsv(
            MultipartFile file,
            String performedBy
    ) {
        appUserService.requireManagerOrAdmin(performedBy);

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("CSV file is required.");
        }

        int importedCount = 0;
        int skippedCount = 0;

        Set<String> importedSkus = new HashSet<>();

        try (
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8)
                );
                CSVParser csvParser = CSVFormat.DEFAULT.builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .setTrim(true)
                        .get()
                        .parse(reader)
        ) {
            for (CSVRecord record : csvParser) {
                String sku = getRequiredText(record, "sku");

                if (itemRepository.existsBySku(sku) || importedSkus.contains(sku)) {
                    skippedCount++;
                    continue;
                }

                Item item = new Item();

                item.setSku(sku);
                item.setName(getRequiredText(record, "name"));
                item.setQuantity(0);
                item.setLowStockThreshold(parseInteger(record, "lowStockThreshold"));

                createItem(item, performedBy);

                importedSkus.add(sku);
                importedCount++;
            }

            logger.info(
                    "Items CSV import completed: imported={}, skipped={}, by={}",
                    importedCount,
                    skippedCount,
                    performedBy
            );

            return new ItemImportResult(importedCount, skippedCount);

        } catch (DataIntegrityViolationException e) {
            throw e;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Failed to import CSV: " + e.getMessage()
            );
        }
    }

    private String getRequiredText(CSVRecord record, String columnName) {
        String value = record.get(columnName);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Row " + record.getRecordNumber() + ": " + columnName + " is required."
            );
        }

        return value;
    }

    private Integer parseInteger(CSVRecord record, String columnName) {
        String value = record.get(columnName);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Row " + record.getRecordNumber() + ": " + columnName + " is required."
            );
        }

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Row " + record.getRecordNumber() + ": " + columnName + " must be a number."
            );
        }
    }

    private String validateItemSortField(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return "id";
        }

        return switch (sortBy) {
            case "id", "name", "sku", "quantity", "lowStockThreshold", "createdAt", "updatedAt" -> sortBy;
            default -> "id";
        };
    }

    public PageResponse<Item> getPagedItems(
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        String safeSortBy = validateItemSortField(sortBy);

        Sort.Direction sortDirection =
                "desc".equalsIgnoreCase(direction)
                        ? Sort.Direction.DESC
                        : Sort.Direction.ASC;

        PageRequest pageRequest = PageRequest.of(
                Math.max(page, 0),
                Math.max(size, 1),
                Sort.by(sortDirection, safeSortBy)
        );

        Page<Item> itemPage = itemRepository.findAll(pageRequest);

        return new PageResponse<>(
                itemPage.getContent(),
                itemPage.getNumber(),
                itemPage.getSize(),
                itemPage.getTotalElements(),
                itemPage.getTotalPages(),
                itemPage.isLast()
        );
    }
}