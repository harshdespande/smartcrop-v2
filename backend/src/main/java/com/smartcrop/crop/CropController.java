package com.smartcrop.crop;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/crops")
public class CropController {

    private final CropRepository crops;

    public CropController(CropRepository crops) {
        this.crops = crops;
    }

    @GetMapping
    public List<Crop> list() {
        return crops.findByActiveTrueOrderByNameAsc();
    }
}
