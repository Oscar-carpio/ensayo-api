package com.ensayo.api.sync;

import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sync")
public class SyncController {

    private final SyncService service;

    public SyncController(SyncService service) {
        this.service = service;
    }

    // GET /api/sync?since=1764180000000   (sin since = desde el principio)
    @GetMapping
    public SyncResponse changesSince(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") long since
    ) {
        return service.changesSince(UUID.fromString(jwt.getSubject()), since);
    }
}