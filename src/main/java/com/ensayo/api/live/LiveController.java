package com.ensayo.api.live;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/live")
public class LiveController {

    private final LiveRegistry registry;
    private final LiveAccess access;

    public LiveController(LiveRegistry registry, LiveAccess access) {
        this.registry = registry;
        this.access = access;
    }

    // Los directos activos de MIS setlists o de los que me han compartido. Los más nuevos primero
    @GetMapping
    public List<LiveSessionResponse> active(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        Map<UUID, LiveAccess.VisibleSetlist> visible = access.visibleSetlists(userId);
        return registry.activeSessions().stream()
                .filter(s -> visible.containsKey(s.setlistId()))
                .sorted(Comparator.comparingLong(LiveSnapshot::startedAt).reversed())
                .map(s -> new LiveSessionResponse(
                        s.setlistId(),
                        visible.get(s.setlistId()).name(),
                        visible.get(s.setlistId()).yours(),
                        s.leader(),
                        s.leaderOnline(),
                        s.songId(),
                        s.startedAt(),
                        s.musicians(),
                        s.leader().id().equals(userId)))
                .toList();
    }
}
