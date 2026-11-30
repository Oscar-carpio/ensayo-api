package com.ensayo.api.setlist;

import com.ensayo.api.song.SongRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SetlistService {

    private final SetlistRepository repository;
    private final SongRepository songs;

    public SetlistService(SetlistRepository repository, SongRepository songs) {
        this.repository = repository;
        this.songs = songs;
    }

    @Transactional(readOnly = true)
    public List<SetlistResponse> findAll(UUID ownerId) {
        return repository.findByOwnerIdAndDeletedFalseOrderByNameAsc(ownerId).stream()
                .map(SetlistResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public SetlistResponse findById(UUID ownerId, UUID id) {
        return SetlistResponse.from(getActive(ownerId, id));
    }

    public SetlistResponse save(UUID ownerId, UUID id, SetlistRequest request) {
        checkSongs(ownerId, request.items());

        long now = System.currentTimeMillis();
        Setlist setlist = repository.findById(id).orElseGet(() -> {
            Setlist created = new Setlist(id, ownerId);
            created.setCreatedAt(now);
            return created;
        });
        // Igual que con las canciones: si es de otro, respondemos 404 sin revelar que existe
        if (!setlist.getOwnerId().equals(ownerId)) {
            throw new SetlistNotFoundException(id);
        }

        setlist.setName(request.name());
        setlist.setDate(request.date());
        setlist.setDeleted(false);
        setlist.setUpdatedAt(now);

        // La posición es el orden en que llegan: 0, 1, 2...
        List<SetlistItem> items = new ArrayList<>();
        for (int i = 0; i < request.items().size(); i++) {
            SetlistItemRequest item = request.items().get(i);
            items.add(new SetlistItem(item.songId(), i, item.semitones()));
        }
        setlist.replaceItems(items);

        return SetlistResponse.from(repository.save(setlist));
    }

    public void delete(UUID ownerId, UUID id) {
        Setlist setlist = getActive(ownerId, id);
        setlist.setDeleted(true);
        setlist.setUpdatedAt(System.currentTimeMillis());
    }

    // Ninguna canción repetida, y todas tienen que ser del usuario
    private void checkSongs(UUID ownerId, List<SetlistItemRequest> items) {
        List<UUID> ids = items.stream().map(SetlistItemRequest::songId).toList();
        Set<UUID> distinct = new HashSet<>(ids);
        if (distinct.size() != ids.size()) {
            throw new InvalidSetlistException("Hay una canción repetida en el setlist");
        }
        if (!distinct.isEmpty() && songs.countByOwnerIdAndIdIn(ownerId, distinct) != distinct.size()) {
            throw new InvalidSetlistException("Alguna canción no existe o no es tuya");
        }
    }

    private Setlist getActive(UUID ownerId, UUID id) {
        return repository.findById(id)
                .filter(setlist -> setlist.getOwnerId().equals(ownerId) && !setlist.isDeleted())
                .orElseThrow(() -> new SetlistNotFoundException(id));
    }
}