package com.ensayo.api.sync;

import com.ensayo.api.setlist.Setlist;
import com.ensayo.api.setlist.SetlistRepository;
import com.ensayo.api.setlist.SetlistResponse;
import com.ensayo.api.song.Song;
import com.ensayo.api.song.SongRepository;
import com.ensayo.api.song.SongResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SyncService {

    // Margen de seguridad: volvemos a mandar los últimos 5 segundos por si un cambio
    // se estaba guardando justo mientras sincronizábamos. Repetir no hace daño (upsert).
    static final long SAFETY_MARGIN_MS = 5_000;

    private final SongRepository songs;
    private final SetlistRepository setlists;

    public SyncService(SongRepository songs, SetlistRepository setlists) {
        this.songs = songs;
        this.setlists = setlists;
    }

    public SyncResponse changesSince(UUID ownerId, long since) {
        // La hora se toma ANTES de consultar: así nunca nos saltamos nada
        long serverTime = System.currentTimeMillis();
        long from = Math.max(0, since - SAFETY_MARGIN_MS);

        List<Song> changedSongs = songs.findByOwnerIdAndUpdatedAtGreaterThan(ownerId, from);
        List<Setlist> changedSetlists = setlists.findByOwnerIdAndUpdatedAtGreaterThan(ownerId, from);

        return new SyncResponse(
                serverTime,
                changedSongs.stream().filter(song -> !song.isDeleted()).map(SongResponse::from).toList(),
                changedSongs.stream().filter(Song::isDeleted).map(Song::getId).toList(),
                changedSetlists.stream().filter(s -> !s.isDeleted()).map(SetlistResponse::from).toList(),
                changedSetlists.stream().filter(Setlist::isDeleted).map(Setlist::getId).toList()
        );
    }
}