package com.smartcrop.explain;

import com.smartcrop.explain.ExplainService.Explanation;
import com.smartcrop.recommend.RecommendRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/explain")
public class ExplainController {

    public record ExplainRequest(@Valid @NotNull RecommendRequest farm, @NotBlank @Size(max = 100) String crop) {
    }

    private final ExplainService service;

    public ExplainController(ExplainService service) {
        this.service = service;
    }

    @PostMapping
    public Explanation explain(@Valid @RequestBody ExplainRequest req, Authentication authentication) {
        return service.explain(req.farm(), req.crop(), authentication.getName());
    }
}
