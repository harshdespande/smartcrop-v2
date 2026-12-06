package com.smartcrop.admin;

import com.smartcrop.admin.AdminDtos.CropRequest;
import com.smartcrop.admin.AdminDtos.Stats;
import com.smartcrop.admin.AdminDtos.UserView;
import com.smartcrop.crop.Crop;
import com.smartcrop.crop.CropRepository;
import com.smartcrop.prices.PriceMath;
import com.smartcrop.user.Role;
import com.smartcrop.user.User;
import com.smartcrop.user.UserRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminService {

    private final UserRepository users;
    private final CropRepository crops;

    public AdminService(UserRepository users, CropRepository crops) {
        this.users = users;
        this.crops = crops;
    }

    public Stats stats() {
        List<User> allUsers = users.findAll();
        long admins = allUsers.stream().filter(u -> u.getRole() == Role.ADMIN).count();
        List<Crop> allCrops = crops.findAll();
        long active = allCrops.stream().filter(Crop::isActive).count();
        long toVerify = allCrops.stream().filter(AdminService::needsSource).count();
        return new Stats(allUsers.size(), allUsers.size() - admins, admins, allCrops.size(), active, toVerify);
    }

    public static boolean needsSource(Crop c) {
        return isMissing(c.getSource()) || isMissing(c.getSourceYear());
    }

    private static boolean isMissing(String value) {
        return value == null || value.isBlank() || value.toLowerCase(Locale.ROOT).contains("verify");
    }

    public List<UserView> users() {
        return users.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(u -> new UserView(u.getId(), u.getName(), u.getEmail(), u.getRole().name(), u.getCreatedAt()))
                .toList();
    }

    public List<Crop> crops() {
        return crops.findAll(Sort.by("name"));
    }

    public Crop crop(Long id) {
        return crops.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Crop not found"));
    }

    @Transactional
    public Crop createCrop(CropRequest req) {
        Crop crop = new Crop();
        apply(crop, req);
        return crops.save(crop);
    }

    @Transactional
    public Crop updateCrop(Long id, CropRequest req) {
        Crop crop = crop(id);
        apply(crop, req);
        return crops.save(crop);
    }

    private void apply(Crop crop, CropRequest req) {
        String name = req.name().trim();
        crops.findByNameIgnoreCase(name)
                .filter(other -> !other.getId().equals(crop.getId()))
                .ifPresent(other -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "A crop named " + name + " already exists");
                });
        if (req.tempMin() >= req.tempMax()) {
            throw bad("Minimum temperature must be lower than maximum temperature");
        }
        for (String soil : req.okSoils()) {
            if (req.idealSoils().contains(soil)) {
                throw bad("A soil cannot be both ideal and OK: " + soil);
            }
        }

        crop.setName(name);
        crop.setMarathiName(blankToNull(req.marathiName()));
        crop.setIdealSoils(String.join("|", req.idealSoils().stream().distinct().toList()));
        crop.setOkSoils(String.join("|", req.okSoils().stream().distinct().toList()));
        crop.setSeasons(String.join("|", req.seasons().stream().distinct().toList()));
        crop.setTempMin(req.tempMin());
        crop.setTempMax(req.tempMax());
        crop.setWaterNeed(req.waterNeed());
        crop.setCostPerAcre(req.costPerAcre());
        crop.setYieldQPerAcre(req.yieldQPerAcre());
        crop.setPricePerQ(req.pricePerQ());
        crop.setDemand(req.demand());
        crop.setPriceVolatility(req.priceVolatility());
        crop.setWeatherSensitivity(req.weatherSensitivity());
        crop.setDurationDays(req.durationDays());
        crop.setSource(blankToNull(req.source()));
        crop.setSourceYear(blankToNull(req.sourceYear()));
        crop.setMarketNames(blankToNull(String.join("|", PriceMath.names(req.marketNames()))));
        crop.setActive(req.active());
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
