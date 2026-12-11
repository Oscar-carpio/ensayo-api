package com.ensayo.api.notes;

import com.ensayo.api.setlist.Setlist;
import com.ensayo.api.setlist.SetlistNotFoundException;
import com.ensayo.api.setlist.SetlistRepository;
import com.ensayo.api.user.User;
import com.ensayo.api.user.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NoteService {

    // Nombre que se enseña si el autor ya no existe (no debería pasar: ON DELETE CASCADE)
    static final String UNKNOWN_AUTHOR = "Alguien";

    private final SetlistNoteRepository notes;
    private final SetlistRepository setlists;
    private final UserRepository users;

    public NoteService(SetlistNoteRepository notes, SetlistRepository setlists, UserRepository users) {
        this.notes = notes;
        this.setlists = setlists;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> list(UUID userId, UUID setlistId) {
        Setlist setlist = getVisible(userId, setlistId);
        List<SetlistNote> found = notes.findTop100BySetlistIdOrderByCreatedAtDesc(setlistId);

        // Una sola consulta para los nombres de todos los autores
        Set<UUID> authorIds = found.stream().map(SetlistNote::getAuthorId).collect(Collectors.toSet());
        Map<UUID, String> names = users.findAllById(authorIds).stream()
                .collect(Collectors.toMap(User::getId, User::getDisplayName));

        return found.stream()
                .map(note -> toResponse(note, names.getOrDefault(note.getAuthorId(), UNKNOWN_AUTHOR), userId, setlist))
                .toList();
    }

    public NoteResponse add(UUID userId, UUID setlistId, NoteRequest request) {
        Setlist setlist = getVisible(userId, setlistId);
        // strip(): fuera espacios y saltos de línea sobrantes al principio y al final
        SetlistNote note = notes.save(
                new SetlistNote(setlistId, userId, request.text().strip(), System.currentTimeMillis()));
        String authorName = users.findById(userId).map(User::getDisplayName).orElse(UNKNOWN_AUTHOR);
        return toResponse(note, authorName, userId, setlist);
    }

    public void delete(UUID userId, UUID setlistId, UUID noteId) {
        Setlist setlist = getVisible(userId, setlistId);
        SetlistNote note = notes.findByIdAndSetlistId(noteId, setlistId)
                .filter(n -> canDelete(n, userId, setlist))
                .orElseThrow(() -> new NoteNotFoundException(noteId));
        notes.delete(note);
    }

    // El tablón lo ven el dueño y los miembros (lectores y editores).
    // Un invitado que aún no ha aceptado, no. A los demás, 404 como en el resto de la API.
    private Setlist getVisible(UUID userId, UUID setlistId) {
        return setlists.findById(setlistId)
                .filter(s -> !s.isDeleted())
                .filter(s -> s.getOwnerId().equals(userId) || s.getMembers().containsKey(userId))
                .orElseThrow(() -> new SetlistNotFoundException(setlistId));
    }

    // Borra el autor de la nota o el dueño del setlist (para limpiar el tablón)
    private static boolean canDelete(SetlistNote note, UUID userId, Setlist setlist) {
        return note.getAuthorId().equals(userId) || setlist.getOwnerId().equals(userId);
    }

    private static NoteResponse toResponse(SetlistNote note, String authorName, UUID userId, Setlist setlist) {
        return new NoteResponse(
                note.getId(),
                note.getText(),
                note.getCreatedAt(),
                note.getAuthorId(),
                authorName,
                canDelete(note, userId, setlist)
        );
    }
}