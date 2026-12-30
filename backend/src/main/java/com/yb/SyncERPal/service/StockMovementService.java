package com.yb.SyncERPal.service;

import com.yb.SyncERPal.model.*;
import com.yb.SyncERPal.repository.InventoryLocationRepository;
import com.yb.SyncERPal.repository.ItemRepository;
import com.yb.SyncERPal.repository.StockMovementRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StockMovementService {

    private static final Logger logger =
            LoggerFactory.getLogger(StockMovementService.class);

    private final StockMovementRepository stockMovementRepository;
    private final ItemRepository itemRepository;
    private final AuditLogService auditLogService;
    private final AppUserService appUserService;
    private final InventoryLocationRepository inventoryLocationRepository;
    private final InventoryBalanceService inventoryBalanceService;

    public StockMovementService(
            StockMovementRepository stockMovementRepository,
            ItemRepository itemRepository,
            AuditLogService auditLogService,
            AppUserService appUserService,
            InventoryLocationRepository inventoryLocationRepository,
            InventoryBalanceService inventoryBalanceService
    ) {
        this.stockMovementRepository = stockMovementRepository;
        this.itemRepository = itemRepository;
        this.auditLogService = auditLogService;
        this.appUserService = appUserService;
        this.inventoryLocationRepository = inventoryLocationRepository;
        this.inventoryBalanceService = inventoryBalanceService;
    }

    public List<StockMovement> getAllStockMovements() {
        return stockMovementRepository.findAll();
    }

    public List<StockMovement> getStockMovementsByItemId(Long itemId) {
        return stockMovementRepository.findByItemId(itemId);
    }

    private void validateStockMovement(StockMovement stockMovement) {
        if (stockMovement.getItemId() == null) {
            throw new IllegalArgumentException("Item id is required.");
        }

        if (stockMovement.getType() == null) {
            throw new IllegalArgumentException("Movement type is required");
        }

        if (stockMovement.getQuantity() == null) {
            throw new IllegalArgumentException("Movement quantity is required.");
        }

        if (stockMovement.getQuantity() < 0) {
            throw new IllegalArgumentException("Movement quantity cannot be negative.");
        }

        if (stockMovement.getType() != StockMovementType.ADJUSTMENT
                && stockMovement.getQuantity() == 0) {
            throw new IllegalArgumentException("Movement quantity must be greater than 0.");
        }

        if (stockMovement.getLocationId() == null) {
            throw new IllegalArgumentException("Location is required.");
        }
    }

    @Transactional
    public StockMovement createStockMovement(StockMovement stockMovement, String performedBy) {
        appUserService.requireExistingUser(performedBy);

        validateStockMovement(stockMovement);

        Item item = itemRepository.findItemForUpdate(stockMovement.getItemId());

        if (item == null) {
            throw new IllegalArgumentException("Item does not exist.");
        }

        InventoryLocation location = inventoryLocationRepository.findByIdForUpdate(stockMovement.getLocationId());

        if (location == null) {
            throw new IllegalArgumentException("Location does not exist.");
        }

        InventoryBalance inventoryBalance =
                inventoryBalanceService.getOrCreateBalance(
                        stockMovement.getItemId(),
                        stockMovement.getLocationId()
                );

        long currentQuantity = inventoryBalance.getQuantity();
        long movementQuantity = stockMovement.getQuantity();
        long newLocationQuantity = currentQuantity;

        if (stockMovement.getType() == StockMovementType.IN) {
            newLocationQuantity = currentQuantity + movementQuantity;
        } else if (stockMovement.getType() == StockMovementType.OUT) {
            newLocationQuantity = currentQuantity - movementQuantity;
        } else if (stockMovement.getType() == StockMovementType.ADJUSTMENT) {
            newLocationQuantity = movementQuantity;
        }

        if (newLocationQuantity < 0) {
            throw new IllegalArgumentException("Location quantity cannot go below 0.");
        }

        if (newLocationQuantity > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Location quantity exceeds the maximum allowed value.");
        }

        inventoryBalanceService.updateBalance(
                stockMovement.getItemId(),
                stockMovement.getLocationId(),
                (int) newLocationQuantity
        );

        Integer newTotalItemQuantity =
                inventoryBalanceService.getTotalQuantityForItem(stockMovement.getItemId());

        itemRepository.updateQuantity(item.getId(), newTotalItemQuantity);

        StockMovement savedStockMovement = stockMovementRepository.save(stockMovement);

        auditLogService.createAuditLog(
                "CREATE_STOCK_MOVEMENT",
                "STOCK_MOVEMENT",
                savedStockMovement.getId(),
                savedStockMovement.getType() + " " +
                        savedStockMovement.getQuantity() +
                        " for item " + item.getName() + " (" + item.getSku() + ")" +
                        " at location " + location.getName() + " (" + location.getCode() + ")",
                performedBy
        );

        logger.info(
                "Stock movement created: id={}, itemId={}, locationId={}, type={}, quantity={}, by={}",
                savedStockMovement.getId(),
                savedStockMovement.getItemId(),
                savedStockMovement.getLocationId(),
                savedStockMovement.getType(),
                savedStockMovement.getQuantity(),
                performedBy
        );

        return savedStockMovement;
    }

    public String exportStockMovementsAsCsv() {
        List<StockMovement> stockMovements = stockMovementRepository.findAll();

        StringBuilder csv = new StringBuilder();

        csv.append("id,itemId,type,quantity,note,createdAt\n");

        for (StockMovement movement : stockMovements) {
            csv.append(movement.getId()).append(",");
            csv.append(movement.getItemId()).append(",");
            csv.append(movement.getType()).append(",");
            csv.append(movement.getQuantity()).append(",");
            csv.append(escapeCsv(movement.getNote())).append(",");
            csv.append(movement.getCreatedAt()).append("\n");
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

    private String validateStockMovementSortField(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return "createdAt";
        }

        return switch (sortBy) {
            case "id", "itemId", "locationId", "type", "quantity", "createdAt" -> sortBy;
            default -> "createdAt";
        };
    }

    public PageResponse<StockMovement> getPagedStockMovements(
            Long itemId,
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        String safeSortBy = validateStockMovementSortField(sortBy);

        Sort.Direction sortDirection = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;

        PageRequest pageRequest = PageRequest.of(
                Math.max(page, 0),
                Math.max(size, 1),
                Sort.by(sortDirection, safeSortBy)
        );

        Page<StockMovement> stockMovementPage;

        if (itemId == null) {
            stockMovementPage = stockMovementRepository.findAll(pageRequest);
        } else {
            stockMovementPage = stockMovementRepository.findByItemId(itemId, pageRequest);
        }

        return new PageResponse<>(
                stockMovementPage.getContent(),
                stockMovementPage.getNumber(),
                stockMovementPage.getSize(),
                stockMovementPage.getTotalElements(),
                stockMovementPage.getTotalPages(),
                stockMovementPage.isLast()
        );
    }
}
