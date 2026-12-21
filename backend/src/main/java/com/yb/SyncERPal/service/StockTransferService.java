package com.yb.SyncERPal.service;

import com.yb.SyncERPal.model.*;
import com.yb.SyncERPal.repository.InventoryLocationRepository;
import com.yb.SyncERPal.repository.ItemRepository;
import com.yb.SyncERPal.repository.StockTransferRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StockTransferService {

    private static final Logger logger =
            LoggerFactory.getLogger(StockTransferService.class);

    private final AppUserService appUserService;
    private final ItemRepository itemRepository;
    private final InventoryLocationRepository inventoryLocationRepository;
    private final InventoryBalanceService inventoryBalanceService;
    private final StockTransferRepository stockTransferRepository;
    private final AuditLogService auditLogService;

    public StockTransferService(
            AppUserService appUserService,
            ItemRepository itemRepository,
            InventoryLocationRepository inventoryLocationRepository,
            InventoryBalanceService inventoryBalanceService,
            StockTransferRepository stockTransferRepository,
            AuditLogService auditLogService
    ) {
        this.appUserService = appUserService;
        this.itemRepository = itemRepository;
        this.inventoryLocationRepository = inventoryLocationRepository;
        this.inventoryBalanceService = inventoryBalanceService;
        this.stockTransferRepository = stockTransferRepository;
        this.auditLogService = auditLogService;
    }

    private void validateTransferRequest(StockTransferRequest request) {
        if (request.getItemId() == null) {
            throw new IllegalArgumentException("Item is required.");
        }

        if (request.getFromLocationId() == null) {
            throw new IllegalArgumentException("Source location is required.");
        }

        if (request.getToLocationId() == null) {
            throw new IllegalArgumentException("Destination location is required.");
        }

        if (request.getFromLocationId().equals(request.getToLocationId())) {
            throw new IllegalArgumentException("Source and destination locations must be different.");
        }

        if (request.getQuantity() == null || request.getQuantity() <= 0) {
            throw new IllegalArgumentException("Transfer quantity must be greater than 0.");
        }
    }

    public List<StockTransfer> getAllStockTransfers() {
        return stockTransferRepository.findAll();
    }

    @Transactional
    public StockTransfer transferStock(StockTransferRequest request, String performedBy) {
        appUserService.requireExistingUser(performedBy);

        validateTransferRequest(request);

        Item item = itemRepository.findItemForUpdate(request.getItemId());

        if (item == null) {
            throw new IllegalArgumentException("Item does not exist.");
        }

        InventoryLocation fromLocation;
        InventoryLocation toLocation;

        if (request.getFromLocationId() < request.getToLocationId()) {
            fromLocation = inventoryLocationRepository.findByIdForUpdate(request.getFromLocationId());
            toLocation = inventoryLocationRepository.findByIdForUpdate(request.getToLocationId());
        } else {
            toLocation = inventoryLocationRepository.findByIdForUpdate(request.getToLocationId());
            fromLocation = inventoryLocationRepository.findByIdForUpdate(request.getFromLocationId());
        }

        if (fromLocation == null) {
            throw new IllegalArgumentException("Source location does not exist.");
        }

        if (toLocation == null) {
            throw new IllegalArgumentException("Destination location does not exist.");
        }

        InventoryBalance fromBalance =
                inventoryBalanceService.getOrCreateBalance(
                        request.getItemId(),
                        request.getFromLocationId()
                );

        InventoryBalance toBalance =
                inventoryBalanceService.getOrCreateBalance(
                        request.getItemId(),
                        request.getToLocationId()
                );

        long transferQuantity = request.getQuantity();
        long newFromQuantity = fromBalance.getQuantity() - transferQuantity;

        if (newFromQuantity < 0) {
            throw new IllegalArgumentException("Source location quantity cannot go below 0.");
        }

        long newToQuantity = toBalance.getQuantity() + transferQuantity;

        if (newToQuantity < 0 || newToQuantity > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Destination location quantity is outside the allowed range.");
        }

        inventoryBalanceService.updateBalance(
                request.getItemId(),
                request.getFromLocationId(),
                (int) newFromQuantity
        );

        inventoryBalanceService.updateBalance(
                request.getItemId(),
                request.getToLocationId(),
                (int) newToQuantity
        );

        Integer newTotalItemQuantity =
                inventoryBalanceService.getTotalQuantityForItem(request.getItemId());

        itemRepository.updateQuantity(item.getId(), newTotalItemQuantity);

        StockTransfer stockTransfer = new StockTransfer(
                request.getItemId(),
                request.getFromLocationId(),
                request.getToLocationId(),
                request.getQuantity(),
                request.getNote(),
                performedBy
        );

        StockTransfer savedStockTransfer = stockTransferRepository.save(stockTransfer);

        auditLogService.createAuditLog(
                "TRANSFER_STOCK",
                "STOCK_TRANSFER",
                savedStockTransfer.getId(),
                "Transferred " + request.getQuantity() +
                        " of item " + item.getName() + " (" + item.getSku() + ")" +
                        " from " + fromLocation.getName() + " (" + fromLocation.getCode() + ")" +
                        " to " + toLocation.getName() + " (" + toLocation.getCode() + ")",
                performedBy
        );

        logger.info(
                "Stock transfer created: id={}, itemId={}, fromLocationId={}, toLocationId={}, quantity={}, by={}",
                savedStockTransfer.getId(),
                savedStockTransfer.getItemId(),
                savedStockTransfer.getFromLocationId(),
                savedStockTransfer.getToLocationId(),
                savedStockTransfer.getQuantity(),
                performedBy
        );

        return savedStockTransfer;
    }

    public String exportStockTransfersAsCsv() {
        StringBuilder csv = new StringBuilder();

        csv.append("id,itemId,fromLocationId,toLocationId,quantity,note,performedBy,createdAt\n");

        for (StockTransfer stockTransfer : getAllStockTransfers()) {
            csv.append(stockTransfer.getId()).append(",");
            csv.append(stockTransfer.getItemId()).append(",");
            csv.append(stockTransfer.getFromLocationId()).append(",");
            csv.append(stockTransfer.getToLocationId()).append(",");
            csv.append(stockTransfer.getQuantity()).append(",");
            csv.append(escapeCsv(stockTransfer.getNote())).append(",");
            csv.append(escapeCsv(stockTransfer.getPerformedBy())).append(",");
            csv.append(stockTransfer.getCreatedAt()).append("\n");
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

    private String validateStockTransferSortField(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return "createdAt";
        }

        return switch (sortBy) {
            case "id", "itemId", "fromLocationId", "toLocationId", "quantity", "performedBy", "createdAt" -> sortBy;
            default -> "createdAt";
        };
    }

    public PageResponse<StockTransfer> getPagedStockTransfers(
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        String safeSortBy = validateStockTransferSortField(sortBy);

        Sort.Direction sortDirection =
                "asc".equalsIgnoreCase(direction)
                        ? Sort.Direction.ASC
                        : Sort.Direction.DESC;

        PageRequest pageRequest = PageRequest.of(
                Math.max(page, 0),
                Math.max(size, 1),
                Sort.by(sortDirection, safeSortBy)
        );

        Page<StockTransfer> stockTransferPage =
                stockTransferRepository.findAll(pageRequest);

        return new PageResponse<>(
                stockTransferPage.getContent(),
                stockTransferPage.getNumber(),
                stockTransferPage.getSize(),
                stockTransferPage.getTotalElements(),
                stockTransferPage.getTotalPages(),
                stockTransferPage.isLast()
        );
    }
}