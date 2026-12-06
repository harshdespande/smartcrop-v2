package com.smartcrop.prices;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarketPriceRepository extends JpaRepository<MarketPrice, Long> {

    List<MarketPrice> findByCommodityInAndArrivalDateGreaterThanEqual(Collection<String> commodities, LocalDate since);

    void deleteByCommodityAndArrivalDateIn(String commodity, Collection<LocalDate> dates);

    Optional<MarketPrice> findTopByOrderByArrivalDateDesc();
}
