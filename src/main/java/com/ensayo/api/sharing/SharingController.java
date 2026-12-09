package com.ensayo.api.sharing;

import com.ensayo.api.setlist.SetlistRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SharingController {

    private final SharingService service;

    public SharingController(SharingService service) {
        this.service = service;
    }

    @GetMapping("/api/setlists/{id}/members")
    public List<MemberResponse> members(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.members(userId(jwt), id);
    }

    // PUT porque es idempotente: repetirlo deja lo mismo. Sirve también para cambiar el rol.
    // required = false: se puede llamar sin cuerpo (entonces es VIEWER)
    @PutMapping("/api/setlists/{id}/members/{userId}")
    public List<MemberResponse> addMember(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @PathVariable UUID userId,
            @RequestBody(required = false) MemberRequest request
    ) {
        return service.addMember(userId(jwt), id, userId, request == null ? null : request.role());
    }

    @DeleteMapping("/api/setlists/{id}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @PathVariable UUID userId
    ) {
        service.removeMember(userId(jwt), id, userId);
    }

    @GetMapping("/api/shared/setlists")
    public List<SharedSetlistResponse> sharedWithMe(@AuthenticationPrincipal Jwt jwt) {
        return service.sharedWith(userId(jwt));
    }

    // Solo para EDITORES: mismo cuerpo que PUT /api/setlists/{id}
    @PutMapping("/api/shared/setlists/{id}")
    public SharedSetlistResponse updateShared(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody SetlistRequest request
    ) {
        return service.updateShared(userId(jwt), id, request);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}