package com.ensayo.api.live;

import com.ensayo.api.setlist.MemberRole;
import com.ensayo.api.setlist.Setlist;
import com.ensayo.api.setlist.SetlistRepository;
import com.ensayo.api.user.User;
import com.ensayo.api.user.UserRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Las mismas reglas que el resto de la API: un setlist lo ven su dueño y sus miembros.
// Dirigir: el dueño o un EDITOR. Los invitados que no han aceptado, nada.
@Service
@Transactional(readOnly = true)
public class LiveAccess {

    private final SetlistRepository setlists;
    private final UserRepository users;

    public LiveAccess(SetlistRepository setlists, UserRepository users) {
        this.setlists = setlists;
        this.users = users;
    }

    // vacío = no existe o no es tuyo (la app recibe un 404 y no sabe cuál de las dos)
    public Optional<LiveParticipant> participant(UUID userId, UUID setlistId) {
        Optional<Setlist> found = setlists.findById(setlistId)
                .filter(s -> !s.isDeleted())
                .filter(s -> s.getOwnerId().equals(userId) || s.getMembers().containsKey(userId));
        Optional<User> user = users.findById(userId);
        if (found.isEmpty() || user.isEmpty()) {
            return Optional.empty();
        }
        Setlist setlist = found.get();
        boolean canLead = setlist.getOwnerId().equals(userId)
                || setlist.getMembers().get(userId) == MemberRole.EDITOR;
        return Optional.of(new LiveParticipant(
                userId, user.get().getDisplayName(), user.get().getAvatar(), canLead));
    }

    // Los setlists que puedo ver, por id: los míos y los que me han compartido
    public Map<UUID, VisibleSetlist> visibleSetlists(UUID userId) {
        Map<UUID, VisibleSetlist> visible = new HashMap<>();
        setlists.findSharedWith(userId)
                .forEach(s -> visible.put(s.getId(), new VisibleSetlist(s.getName(), false)));
        setlists.findByOwnerIdAndDeletedFalseOrderByNameAsc(userId)
                .forEach(s -> visible.put(s.getId(), new VisibleSetlist(s.getName(), true)));
        return visible;
    }

    // yours = es tuyo (en la app está en "Mis setlists"); false = te lo compartieron
    public record VisibleSetlist(String name, boolean yours) {
    }
}
