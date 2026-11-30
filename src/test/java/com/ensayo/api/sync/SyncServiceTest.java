package com.ensayo.api.sync;

import static org.assertj.core.api.Assertions.assertThat;

import com.ensayo.api.TestcontainersConfiguration;
import com.ensayo.api.setlist.SetlistItemRequest;
import com.ensayo.api.setlist.SetlistRequest;
import com.ensayo.api.setlist.SetlistService;
import com.ensayo.api.song.SongRequest;
import com.ensayo.api.song.SongResponse;
import com.ensayo.api.song.SongService;
import com.ensayo.api.user.User;
import com.ensayo.api.user.UserRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class SyncServiceTest {

    @Autowired
    private SyncService service;

    @Autowired
    private SongService songs;

    @Autowired
    private SetlistService setlists;

    @Autowired
    private UserRepository users;

    private UUID owner;

    @BeforeEach
    void createOwner() {
        owner = createUser("musico@example.com");
    }

    @Test
    void laPrimeraSincronizacionLoTraeTodo() {
        UUID song = createSong(owner, "Amazing Grace");
        UUID setlist = UUID.randomUUID();
        setlists.save(owner, setlist, new SetlistRequest("Domingo", null,
                List.of(new SetlistItemRequest(song, 0))));

        SyncResponse response = service.changesSince(owner, 0);

        assertThat(response.songs()).extracting(SongResponse::id).containsExactly(song);
        assertThat(response.setlists()).hasSize(1);
        assertThat(response.serverTime()).isPositive();
    }

    @Test
    void loBorradoLlegaComoIdBorrado() {
        UUID song = createSong(owner, "Amazing Grace");
        songs.delete(owner, song);

        SyncResponse response = service.changesSince(owner, 0);

        assertThat(response.songs()).isEmpty();
        assertThat(response.deletedSongIds()).containsExactly(song);
    }

    @Test
    void noTraeNadaDeOtroUsuarioNiNadaAnteriorASince() {
        createSong(createUser("otro@example.com"), "Ajena");
        createSong(owner, "Mía");

        // Como si la última sync hubiera sido dentro de un minuto: nada es "nuevo"
        long future = System.currentTimeMillis() + 60_000;
        SyncResponse response = service.changesSince(owner, future);

        assertThat(response.songs()).isEmpty();
        assertThat(service.changesSince(owner, 0).songs()).hasSize(1);
    }

    private UUID createUser(String email) {
        User user = new User(UUID.randomUUID(), email, "hash", System.currentTimeMillis());
        return users.save(user).getId();
    }

    private UUID createSong(UUID ownerId, String title) {
        UUID id = UUID.randomUUID();
        songs.save(ownerId, id, new SongRequest(title, null, "G", "[G]" + title));
        return id;
    }
}