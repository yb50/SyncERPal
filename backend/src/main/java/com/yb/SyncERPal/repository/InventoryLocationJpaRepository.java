package com.yb.SyncERPal.repository;

import com.yb.SyncERPal.model.InventoryLocation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InventoryLocationJpaRepository extends JpaRepository<InventoryLocation, Long> {

    boolean existsByCode(String code);

    List<InventoryLocation> findAllByOrderByCodeAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM InventoryLocation l WHERE l.id = :id")
    Optional<InventoryLocation> findLocationByIdForUpdate(@Param("id") Long id);
}