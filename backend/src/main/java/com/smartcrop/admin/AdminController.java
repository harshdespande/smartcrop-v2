package com.smartcrop.admin;

import com.smartcrop.admin.AdminDtos.CropRequest;
import com.smartcrop.admin.AdminDtos.Stats;
import com.smartcrop.admin.AdminDtos.UserView;
import com.smartcrop.crop.Crop;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService admin;

    public AdminController(AdminService admin) {
        this.admin = admin;
    }

    @GetMapping("/ping")
    public Map<String, String> ping(Authentication authentication) {
        return Map.of("message", "Hello Admin " + authentication.getName());
    }

    @GetMapping("/stats")
    public Stats stats() {
        return admin.stats();
    }

    @GetMapping("/users")
    public List<UserView> users() {
        return admin.users();
    }

    @GetMapping("/crops")
    public List<Crop> crops() {
        return admin.crops();
    }

    @GetMapping("/crops/{id}")
    public Crop crop(@PathVariable Long id) {
        return admin.crop(id);
    }

    @PostMapping("/crops")
    @ResponseStatus(HttpStatus.CREATED)
    public Crop createCrop(@Valid @RequestBody CropRequest req) {
        return admin.createCrop(req);
    }

    @PutMapping("/crops/{id}")
    public Crop updateCrop(@PathVariable Long id, @Valid @RequestBody CropRequest req) {
        return admin.updateCrop(id, req);
    }
}
