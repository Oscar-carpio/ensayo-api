package com.ensayo.api.sharing;

import com.ensayo.api.setlist.InvalidSetlistException;
import com.ensayo.api.setlist.MemberRole;
import com.ensayo.api.setlist.Setlist;
import com.ensayo.api.setlist.SetlistItem;
import com.ensayo.api.setlist.SetlistItemRequest;
import com.ensayo.api.setlist.SetlistNotFoundException;
import com.ensayo.api.setlist.SetlistRepository;
import com.ensayo.api.setlist.SetlistRequest;
import com.ensayo.api.song.Song;
import com.ensayo.api.song.SongRepository;
import com.ensayo.api.song.SongResponse;
import com.ensayo.api.user.User;
import com.ensayo.api.user.UserNotFoundException;
import com.ensayo.api.user.UserRepository;
import com.ensayo.api.user.UserSummary;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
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
public class SharingService {

    static final int MAX_MEMBERS = 20;

    private final SetlistRepository setlists;
    private final SongRepository songs;
    private final UserRepository users;

    public SharingService(SetlistRepository setlists, SongRepository songs, UserRepository users) {
        this.setlists = setlists;
        this.songs = songs;
        this.users = users;
    }

    // ---------- Lado del DUEÑO ----------

    @Transactional(readOnly = true)
    public List<MemberResponse> members(UUID ownerId, UUID setlistId) {
        return memberResponses(getOwned(ownerId, setlistId));
    }

    // Añade al músico o, si ya estaba, le cambia el rol. role null = VIEWER
    public List<MemberResponse> addMember(UUID ownerId, UUID setlistId, UUID memberId, MemberRole role) {
        Setlist setlist = getOwned(ownerId, setlistId);
        if (memberId.equals(ownerId)) {
            throw new InvalidMemberException("No puedes compartir un setlist contigo mismo");
        }
        if (!users.existsById(memberId)) {
            throw new UserNotFoundException(memberId);
        }
        boolean isNew = !setlist.getMembers().containsKey(memberId);
        if (isNew && setlist.getMembers().size() >= MAX_MEMBERS) {
            throw new InvalidMemberException("Máximo " + MAX_MEMBERS + " músicos por setlist");
        }
        // put en un Map: si ya estaba, solo cambia el valor (el rol). Idempotente
        setlist.getMembers().put(memberId, role == null ? MemberRole.VIEWER : role);
        return memberResponses(setlist);
    }

    // Lo puede hacer el dueño (quitar a alguien) o el propio músico (salirse)
    public void removeMember(UUID currentUserId, UUID setlistId, UUID memberId) {
        Setlist setlist = setlists.findById(setlistId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new SetlistNotFoundException(setlistId));
        boolean isOwner = setlist.getOwnerId().equals(currentUserId);
        boolean isLeaving = currentUserId.equals(memberId) && setlist.getMembers().containsKey(memberId);
        if (!isOwner && !isLeaving) {
            throw new SetlistNotFoundException(setlistId);
        }
        setlist.getMembers().remove(memberId);
    }

    // ---------- Lado del MÚSICO ----------

    @Transactional(readOnly = true)
    public List<SharedSetlistResponse> sharedWith(UUID userId) {
        return setlists.findSharedWith(userId).stream()
                .map(setlist -> toShared(setlist, userId))
                .toList();
    }

    // Un EDITOR guarda cambios: nombre, fecha, orden, tonos y quitar canciones.
    // Canciones NUEVAS no: tienen que ser del dueño y eso solo lo decide él.
    public SharedSetlistResponse updateShared(UUID userId, UUID setlistId, SetlistRequest request) {
        Setlist setlist = setlists.findById(setlistId)
                .filter(s -> !s.isDeleted() && s.getMembers().get(userId) == MemberRole.EDITOR)
                .orElseThrow(() -> new SetlistNotFoundException(setlistId));

        Set<UUID> current = setlist.getItems().stream()
                .map(SetlistItem::getSongId)
                .collect(Collectors.toSet());
        List<UUID> requested = request.items().stream().map(SetlistItemRequest::songId).toList();
        if (new HashSet<>(requested).size() != requested.size()) {
            throw new InvalidSetlistException("Hay una canción repetida en el setlist");
        }
        if (!current.containsAll(requested)) {
            throw new InvalidSetlistException("Solo el dueño puede añadir canciones nuevas");
        }

        setlist.setName(request.name());
        setlist.setDate(request.date());
        setlist.setUpdatedAt(System.currentTimeMillis());
        List<SetlistItem> items = new ArrayList<>();
        for (int i = 0; i < request.items().size(); i++) {
            SetlistItemRequest item = request.items().get(i);
            items.add(new SetlistItem(item.songId(), i, item.semitones()));
        }
        setlist.replaceItems(items);
        return toShared(setlist, userId);
    }

    private SharedSetlistResponse toShared(Setlist setlist, UUID userId) {
        List<UUID> songIds = setlist.getItems().stream().map(SetlistItem::getSongId).toList();
        // Una sola consulta para todas las canciones del setlist
        Map<UUID, Song> songsById = songs.findAllById(songIds).stream()
                .filter(song -> !song.isDeleted())
                .collect(Collectors.toMap(Song::getId, Function.identity()));

        List<SharedSongResponse> items = setlist.getItems().stream()
                .filter(item -> songsById.containsKey(item.getSongId()))
                .map(item -> new SharedSongResponse(
                        item.getPosition(),
                        item.getSemitones(),
                        SongResponse.from(songsById.get(item.getSongId()))))
                .toList();

        User owner = users.findById(setlist.getOwnerId())
                .orElseThrow(() -> new UserNotFoundException(setlist.getOwnerId()));

        // El setlist "cambia" para el músico si cambia él o cualquiera de sus canciones
        long updatedAt = items.stream()
                .mapToLong(item -> item.song().updatedAt())
                .reduce(setlist.getUpdatedAt(), Math::max);

        return new SharedSetlistResponse(
                setlist.getId(),
                setlist.getName(),
                setlist.getDate(),
                updatedAt,
                UserSummary.from(owner),
                setlist.getMembers().get(userId),
                items
        );
    }

    // ---------- Ayudantes ----------

    private Setlist getOwned(UUID ownerId, UUID setlistId) {
        // Si no es tuyo, 404: igual que en el resto de la API, no revelamos que existe
        return setlists.findById(setlistId)
                .filter(s -> s.getOwnerId().equals(ownerId) && !s.isDeleted())
                .orElseThrow(() -> new SetlistNotFoundException(setlistId));
    }

    private List<MemberResponse> memberResponses(Setlist setlist) {
        Map<UUID, MemberRole> members = setlist.getMembers();
        return users.findAllById(members.keySet()).stream()
                .map(user -> MemberResponse.from(user, members.get(user.getId())))
                .sorted(Comparator.comparing(MemberResponse::displayName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }
}