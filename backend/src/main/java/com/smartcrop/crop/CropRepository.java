package com.smartcrop.crop;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CropRepository extends JpaRepository<Crop, Long> {
    List<Crop> findByActiveTrueOrderByNameAsc();

    Optional<Crop> findByNameIgnoreCase(String name);
}
