package com.ensayo.api.notes;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/setlists/{setlistId}/notes")
public class NoteController {

    private final NoteService service;

    public NoteController(NoteService service) {
        this.service = service;
    }

    @GetMapping
    public List<NoteResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID setlistId) {
        return service.list(userId(jwt), setlistId);
    }

    // POST (no PUT) porque el id de la nota lo inventa el servidor. 201 = "creado"
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteResponse add(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID setlistId,
            @Valid @RequestBody NoteRequest request
    ) {
        return service.add(userId(jwt), setlistId, request);
    }

    @DeleteMapping("/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID setlistId,
            @PathVariable UUID noteId
    ) {
        service.delete(userId(jwt), setlistId, noteId);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}