
package com.tomato.tomato_live.rider.repository;

import com.tomato.tomato_live.rider.entity.RiderProfile;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RiderProfileRepository
        extends JpaRepository<RiderProfile, Long> {

    Optional<RiderProfile> findByUser_Id(Long userId);

    Optional<RiderProfile> findByVehicleNumber(String vehicleNumber);

    boolean existsByUser_Id(Long userId);

    boolean existsByVehicleNumber(String vehicleNumber);

    List<RiderProfile> findByAvailableTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RiderProfile r WHERE r.id = :profileId")
    Optional<RiderProfile> findByIdWithLock(
            @Param("profileId") Long profileId
    );
}
