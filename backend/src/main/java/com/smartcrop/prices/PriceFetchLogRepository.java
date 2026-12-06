package com.smartcrop.prices;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PriceFetchLogRepository extends JpaRepository<PriceFetchLog, Long> {
    List<PriceFetchLog> findTop10ByOrderByStartedAtDesc();
}
