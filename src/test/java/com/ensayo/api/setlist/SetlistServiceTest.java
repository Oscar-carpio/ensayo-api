package com.ensayo.api.setlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ensayo.api.TestcontainersConfiguration;
import com.ensayo.api.song.SongRequest;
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
class SetlistServiceTest {

    @Autowired
    private SetlistService service;

    @Autowired
    private SongService songs;

    @Autowired
    private UserRepository users;

    private UUID owner;
    private UUID song1;
    private UUID song2;

    @BeforeEach
    void setUp() {
        owner = createUser("musico@example.com");
        song1 = createSong(owner, "Amazing Grace");
        song2 = createSong(owner, "How Great Thou Art");
    }

    @Test
    void guardarUnSetlistPoneLasPosicionesEnElOrdenRecibido() {
        UUID id = UUID.randomUUID();
        SetlistRequest request = new SetlistRequest("Domingo", null, List.of(
                new SetlistItemRequest(song2, 0),
                new SetlistItemRequest(song1, 2)
        ));

        SetlistResponse saved = service.save(owner, id, request);

        assertThat(saved.items()).extracting(SetlistItemResponse::songId).containsExactly(song2, song1);
        assertThat(saved.items()).extracting(SetlistItemResponse::position).containsExactly(0, 1);
        assertThat(saved.items().get(1).semitones()).isEqualTo(2);
    }

    @Test
    void guardarOtraVezReemplazaLasCanciones() {
        UUID id = UUID.randomUUID();
        service.save(owner, id, new SetlistRequest("Domingo", null, List.of(
                new SetlistItemRequest(song1, 0),
                new SetlistItemRequest(song2, 0)
        )));

        service.save(owner, id, new SetlistRequest("Domingo", null, List.of(
                new SetlistItemRequest(song2, 0)
        )));

        assertThat(service.findById(owner, id).items())
                .extracting(SetlistItemResponse::songId)
                .containsExactly(song2);
    }

    @Test
    void noSePuedeMeterUnaCancionDeOtroUsuarioNiRepetida() {
        UUID otro = createUser("otro@example.com");
        UUID cancionAjena = createSong(otro, "Ajena");

        assertThatThrownBy(() -> service.save(owner, UUID.randomUUID(), new SetlistRequest("Mal", null,
                List.of(new SetlistItemRequest(cancionAjena, 0)))))
                .isInstanceOf(InvalidSetlistException.class);

        assertThatThrownBy(() -> service.save(owner, UUID.randomUUID(), new SetlistRequest("Mal", null,
                List.of(new SetlistItemRequest(song1, 0), new SetlistItemRequest(song1, 0)))))
                .isInstanceOf(InvalidSetlistException.class);
    }

    @Test
    void borrarLoOcultaYOtroUsuarioNoLoVe() {
        UUID id = UUID.randomUUID();
        service.save(owner, id, new SetlistRequest("Domingo", null, List.of()));
        UUID intruso = createUser("intruso@example.com");

        assertThatThrownBy(() -> service.findById(intruso, id))
                .isInstanceOf(SetlistNotFoundException.class);

        service.delete(owner, id);

        assertThat(service.findAll(owner)).isEmpty();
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