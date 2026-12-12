package com.ensayo.api.notes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;

import com.ensayo.api.TestcontainersConfiguration;
import com.ensayo.api.setlist.SetlistNotFoundException;
import com.ensayo.api.setlist.SetlistRequest;
import com.ensayo.api.setlist.SetlistService;
import com.ensayo.api.sharing.SharingService;
import com.ensayo.api.user.Avatar;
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
class NoteServiceTest {

    @Autowired
    private NoteService service;

    @Autowired
    private SharingService sharing;

    @Autowired
    private SetlistService setlists;

    @Autowired
    private UserRepository users;

    private UUID lider;
    private UUID musico;
    private UUID setlistId;

    @BeforeEach
    void setUp() {
        lider = createUser("lider@example.com", "Lidia");
        musico = createUser("musico@example.com", "Mario");
        setlistId = UUID.randomUUID();
        setlists.save(lider, setlistId, new SetlistRequest("Domingo", null, List.of()));
        // Mario entra al setlist: invitación + aceptar
        sharing.addMember(lider, setlistId, musico, null);
        sharing.acceptInvitation(musico, setlistId);
    }

    @Test
    void duenoYMiembroEscribenYLeenElMismoTablonDeMasNuevaAMasVieja() throws InterruptedException {
        service.add(lider, setlistId, new NoteRequest("Empezamos a las 18:00"));
        Thread.sleep(5);
        service.add(musico, setlistId, new NoteRequest("  Llevo el capo  \n"));

        List<NoteResponse> seenByLider = service.list(lider, setlistId);
        List<NoteResponse> seenByMusico = service.list(musico, setlistId);

        assertThat(seenByLider).extracting(NoteResponse::text)
                .containsExactly("Llevo el capo", "Empezamos a las 18:00");
        assertThat(seenByLider).extracting(NoteResponse::authorName).containsExactly("Mario", "Lidia");
        assertThat(seenByMusico).hasSize(2);
    }

    @Test
    void canDeleteEsTrueParaElAutorYParaElDueno() {
        service.add(lider, setlistId, new NoteRequest("Nota del líder"));
        service.add(musico, setlistId, new NoteRequest("Nota del músico"));

        // El dueño puede borrarlas todas
        assertThat(service.list(lider, setlistId)).allMatch(NoteResponse::canDelete);
        // El músico solo la suya
        assertThat(service.list(musico, setlistId))
                .filteredOn(NoteResponse::canDelete)
                .extracting(NoteResponse::text)
                .containsExactly("Nota del músico");
    }

    @Test
    void elMusicoNoPuedeBorrarLaNotaDelDuenoPeroElDuenoSiLaDelMusico() {
        NoteResponse delLider = service.add(lider, setlistId, new NoteRequest("Del líder"));
        NoteResponse delMusico = service.add(musico, setlistId, new NoteRequest("Del músico"));

        assertThatThrownBy(() -> service.delete(musico, setlistId, delLider.id()))
                .isInstanceOf(NoteNotFoundException.class);

        service.delete(lider, setlistId, delMusico.id());
        assertThat(service.list(lider, setlistId)).extracting(NoteResponse::text)
                .containsExactly("Del líder");
    }

    @Test
    void unExtranoOUnInvitadoSinAceptarNoVenElTablon() {
        UUID extrano = createUser("extrano@example.com", "Extraño");
        UUID invitado = createUser("invitado@example.com", "Inés");
        sharing.addMember(lider, setlistId, invitado, null);

        assertThatThrownBy(() -> service.list(extrano, setlistId))
                .isInstanceOf(SetlistNotFoundException.class);
        assertThatThrownBy(() -> service.add(invitado, setlistId, new NoteRequest("Hola")))
                .isInstanceOf(SetlistNotFoundException.class);
    }

    @Test
    void siElMusicoSaleDelSetlistDejaDeVerLoPeroSusNotasSeQuedan() {
        service.add(musico, setlistId, new NoteRequest("Yo traigo el teclado"));

        sharing.removeMember(musico, setlistId, musico);

        assertThatThrownBy(() -> service.list(musico, setlistId))
                .isInstanceOf(SetlistNotFoundException.class);
        assertThat(service.list(lider, setlistId)).extracting(NoteResponse::authorName)
                .containsExactly("Mario");
    }

    @Test
    void noSeBorraUnaNotaPasandoOtroSetlist() {
        UUID otroSetlist = UUID.randomUUID();
        setlists.save(lider, otroSetlist, new SetlistRequest("Sábado", null, List.of()));
        NoteResponse nota = service.add(lider, setlistId, new NoteRequest("Del domingo"));

        assertThatThrownBy(() -> service.delete(lider, otroSetlist, nota.id()))
                .isInstanceOf(NoteNotFoundException.class);
    }

    // Guía 25: cada nota lleva el avatar de su autor (o null si no ha elegido)
    @Test
    void cadaNotaLlevaElAvatarDeSuAutor() {
        User lidia = users.findById(lider).orElseThrow();
        lidia.setAvatar(Avatar.FUEGO);
        users.save(lidia);

        service.add(lider, setlistId, new NoteRequest("Ensayo a las 18:00"));
        service.add(musico, setlistId, new NoteRequest("Llevo el capo"));

        assertThat(service.list(musico, setlistId))
                .extracting(NoteResponse::authorName, NoteResponse::authorAvatar)
                .containsExactlyInAnyOrder(
                        tuple("Lidia", Avatar.FUEGO),
                        tuple("Mario", null));
    }

    private UUID createUser(String email, String name) {
        return users.save(new User(UUID.randomUUID(), email, "hash", name, System.currentTimeMillis())).getId();
    }
}