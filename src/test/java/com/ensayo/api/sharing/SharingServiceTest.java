package com.ensayo.api.sharing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.ensayo.api.TestcontainersConfiguration;
import com.ensayo.api.setlist.InvalidSetlistException;
import com.ensayo.api.setlist.MemberRole;
import com.ensayo.api.setlist.SetlistItemRequest;
import com.ensayo.api.setlist.SetlistItemResponse;
import com.ensayo.api.setlist.SetlistNotFoundException;
import com.ensayo.api.setlist.SetlistRequest;
import com.ensayo.api.setlist.SetlistService;
import com.ensayo.api.song.SongRequest;
import com.ensayo.api.song.SongService;
import com.ensayo.api.user.User;
import com.ensayo.api.user.UserNotFoundException;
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
class SharingServiceTest {

    @Autowired
    private SharingService service;

    @Autowired
    private SetlistService setlists;

    @Autowired
    private SongService songs;

    @Autowired
    private UserRepository users;

    private UUID lider;
    private UUID musico;
    private UUID setlistId;
    private UUID song1;
    private UUID song2;

    @BeforeEach
    void setUp() {
        lider = createUser("lider@example.com", "Lidia");
        musico = createUser("musico@example.com", "Mario");
        song1 = createSong(lider, "Amazing Grace");
        song2 = createSong(lider, "How Great Thou Art");
        setlistId = UUID.randomUUID();
        setlists.save(lider, setlistId, new SetlistRequest("Domingo", null, List.of(
                new SetlistItemRequest(song2, 0),
                new SetlistItemRequest(song1, 3)
        )));
    }

    // ---------- Invitaciones (guía 23) ----------

    @Test
    void anadirAUnMusicoLeMandaUnaInvitacionYNoEntraHastaAceptar() {
        List<MemberResponse> members = service.addMember(lider, setlistId, musico, null);

        // El dueño lo ve en la lista, pero como pendiente
        assertThat(members).extracting(MemberResponse::displayName, MemberResponse::pending)
                .containsExactly(tuple("Mario", true));
        // El músico todavía NO ve el setlist, pero sí la invitación
        assertThat(service.sharedWith(musico)).isEmpty();
        List<InvitationResponse> invitations = service.invitations(musico);
        assertThat(invitations).hasSize(1);
        InvitationResponse invitation = invitations.getFirst();
        assertThat(invitation.setlistName()).isEqualTo("Domingo");
        assertThat(invitation.owner().displayName()).isEqualTo("Lidia");
        assertThat(invitation.songCount()).isEqualTo(2);
        assertThat(invitation.role()).isEqualTo(MemberRole.VIEWER);
    }

    @Test
    void alAceptarPasaASerMiembroYLaInvitacionDesaparece() {
        service.addMember(lider, setlistId, musico, MemberRole.EDITOR);

        SharedSetlistResponse accepted = service.acceptInvitation(musico, setlistId);

        assertThat(accepted.name()).isEqualTo("Domingo");
        assertThat(accepted.myRole()).isEqualTo(MemberRole.EDITOR);
        assertThat(service.invitations(musico)).isEmpty();
        assertThat(service.sharedWith(musico)).hasSize(1);
        assertThat(service.members(lider, setlistId)).extracting(MemberResponse::pending)
                .containsExactly(false);
    }

    @Test
    void alRechazarNoEntraYElDuenoYaNoLoVe() {
        service.addMember(lider, setlistId, musico, null);

        service.declineInvitation(musico, setlistId);

        assertThat(service.invitations(musico)).isEmpty();
        assertThat(service.sharedWith(musico)).isEmpty();
        assertThat(service.members(lider, setlistId)).isEmpty();
        // Ya no hay nada que aceptar
        assertThatThrownBy(() -> service.acceptInvitation(musico, setlistId))
                .isInstanceOf(InvitationNotFoundException.class);
    }

    @Test
    void invitarDosVecesNoDuplicaYSoloCambiaElRol() {
        service.addMember(lider, setlistId, musico, null);
        List<MemberResponse> members = service.addMember(lider, setlistId, musico, MemberRole.EDITOR);

        assertThat(members).hasSize(1);
        assertThat(members.getFirst().role()).isEqualTo(MemberRole.EDITOR);
        assertThat(service.invitations(musico)).hasSize(1);
    }

    @Test
    void elDuenoPuedeCancelarUnaInvitacion() {
        service.addMember(lider, setlistId, musico, null);

        service.removeMember(lider, setlistId, musico);

        assertThat(service.invitations(musico)).isEmpty();
        assertThat(service.members(lider, setlistId)).isEmpty();
    }

    @Test
    void siElDuenoBorraElSetlistLaInvitacionNoSeEnsena() {
        service.addMember(lider, setlistId, musico, null);

        setlists.delete(lider, setlistId);

        assertThat(service.invitations(musico)).isEmpty();
        assertThatThrownBy(() -> service.acceptInvitation(musico, setlistId))
                .isInstanceOf(InvitationNotFoundException.class);
    }

    @Test
    void nadieAceptaInvitacionesAjenas() {
        UUID otro = createUser("otro@example.com", "Otro");
        service.addMember(lider, setlistId, musico, null);

        assertThatThrownBy(() -> service.acceptInvitation(otro, setlistId))
                .isInstanceOf(InvitationNotFoundException.class);
        assertThatThrownBy(() -> service.declineInvitation(otro, setlistId))
                .isInstanceOf(InvitationNotFoundException.class);
    }

    // ---------- Lo de la guía 20 (ahora pasando por la invitación) ----------

    @Test
    void elMusicoAnadidoVeElSetlistConLasCancionesEnOrden() {
        assertThat(service.sharedWith(musico)).isEmpty();

        share(musico, null);

        List<SharedSetlistResponse> shared = service.sharedWith(musico);
        assertThat(shared).hasSize(1);
        SharedSetlistResponse domingo = shared.getFirst();
        assertThat(domingo.name()).isEqualTo("Domingo");
        assertThat(domingo.owner().displayName()).isEqualTo("Lidia");
        assertThat(domingo.songs()).extracting(s -> s.song().title())
                .containsExactly("How Great Thou Art", "Amazing Grace");
        assertThat(domingo.songs().get(1).semitones()).isEqualTo(3);
    }

    @Test
    void anadirDosVecesNoDuplicaYElDuenoVeLosMiembros() {
        share(musico, null);
        List<MemberResponse> members = service.addMember(lider, setlistId, musico, null);

        assertThat(members).extracting(MemberResponse::displayName).containsExactly("Mario");
        assertThat(service.members(lider, setlistId)).hasSize(1);
        // Ya era miembro: no se le manda otra invitación
        assertThat(service.invitations(musico)).isEmpty();
    }

    @Test
    void noSePuedeCompartirContigoNiConAlguienQueNoExiste() {
        assertThatThrownBy(() -> service.addMember(lider, setlistId, lider, null))
                .isInstanceOf(InvalidMemberException.class);
        assertThatThrownBy(() -> service.addMember(lider, setlistId, UUID.randomUUID(), null))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void soloElDuenoGestionaLosMiembros() {
        share(musico, null);
        UUID otro = createUser("otro@example.com", "Otro");

        // Ni siquiera un miembro puede añadir a más gente ni ver la lista
        assertThatThrownBy(() -> service.addMember(musico, setlistId, otro, null))
                .isInstanceOf(SetlistNotFoundException.class);
        assertThatThrownBy(() -> service.members(musico, setlistId))
                .isInstanceOf(SetlistNotFoundException.class);
        // Y un extraño no puede quitar a nadie
        assertThatThrownBy(() -> service.removeMember(otro, setlistId, musico))
                .isInstanceOf(SetlistNotFoundException.class);
    }

    @Test
    void elMusicoPuedeSalirseYElDuenoPuedeQuitarlo() {
        UUID otro = createUser("otro@example.com", "Otra");
        share(musico, null);
        share(otro, null);

        service.removeMember(musico, setlistId, musico);
        service.removeMember(lider, setlistId, otro);

        assertThat(service.sharedWith(musico)).isEmpty();
        assertThat(service.sharedWith(otro)).isEmpty();
        assertThat(service.members(lider, setlistId)).isEmpty();
    }

    @Test
    void guardarElSetlistOtraVezNoQuitaLosMiembros() {
        share(musico, null);

        setlists.save(lider, setlistId, new SetlistRequest("Domingo (v2)", null,
                List.of(new SetlistItemRequest(song1, 0))));

        assertThat(service.sharedWith(musico)).extracting(SharedSetlistResponse::name)
                .containsExactly("Domingo (v2)");
    }

    @Test
    void cancionesYSetlistsBorradosDesaparecen() {
        share(musico, null);

        songs.delete(lider, song1);
        assertThat(service.sharedWith(musico).getFirst().songs())
                .extracting(s -> s.song().title())
                .containsExactly("How Great Thou Art");

        setlists.delete(lider, setlistId);
        assertThat(service.sharedWith(musico)).isEmpty();
    }

    @Test
    void porDefectoEsLectorYElDuenoPuedeHacerloEditor() {
        share(musico, null);
        assertThat(service.sharedWith(musico).getFirst().myRole()).isEqualTo(MemberRole.VIEWER);

        List<MemberResponse> members = service.addMember(lider, setlistId, musico, MemberRole.EDITOR);

        assertThat(members).extracting(MemberResponse::role).containsExactly(MemberRole.EDITOR);
        assertThat(service.sharedWith(musico).getFirst().myRole()).isEqualTo(MemberRole.EDITOR);
    }

    @Test
    void unEditorPuedeReordenarTransportarYCambiarElNombre() {
        share(musico, MemberRole.EDITOR);

        SharedSetlistResponse updated = service.updateShared(musico, setlistId, new SetlistRequest(
                "Domingo (ensayo)", 5_000L, List.of(
                new SetlistItemRequest(song1, -2),
                new SetlistItemRequest(song2, 0))));

        assertThat(updated.name()).isEqualTo("Domingo (ensayo)");
        assertThat(updated.songs()).extracting(s -> s.song().title())
                .containsExactly("Amazing Grace", "How Great Thou Art");
        // El dueño ve los cambios en SU setlist
        var mine = setlists.findById(lider, setlistId);
        assertThat(mine.name()).isEqualTo("Domingo (ensayo)");
        assertThat(mine.date()).isEqualTo(5_000L);
        assertThat(mine.items()).extracting(SetlistItemResponse::semitones).containsExactly(-2, 0);
    }

    @Test
    void unEditorPuedeQuitarCancionesPeroNoAnadirNuevas() {
        share(musico, MemberRole.EDITOR);
        UUID otra = createSong(lider, "Otra del líder");

        service.updateShared(musico, setlistId, new SetlistRequest("Domingo", null,
                List.of(new SetlistItemRequest(song1, 0))));
        assertThat(setlists.findById(lider, setlistId).items()).hasSize(1);

        assertThatThrownBy(() -> service.updateShared(musico, setlistId, new SetlistRequest("Domingo", null,
                List.of(new SetlistItemRequest(song1, 0), new SetlistItemRequest(otra, 0)))))
                .isInstanceOf(InvalidSetlistException.class);
    }

    @Test
    void unLectorNoPuedeEditar() {
        share(musico, MemberRole.VIEWER);
        UUID extrano = createUser("extrano@example.com", "Extraño");

        SetlistRequest request = new SetlistRequest("Hackeado", null, List.of());
        assertThatThrownBy(() -> service.updateShared(musico, setlistId, request))
                .isInstanceOf(SetlistNotFoundException.class);
        assertThatThrownBy(() -> service.updateShared(extrano, setlistId, request))
                .isInstanceOf(SetlistNotFoundException.class);
    }

    // Invitar + aceptar: lo que antes hacía addMember él solo
    private void share(UUID memberId, MemberRole role) {
        service.addMember(lider, setlistId, memberId, role);
        service.acceptInvitation(memberId, setlistId);
    }

    private UUID createUser(String email, String name) {
        return users.save(new User(UUID.randomUUID(), email, "hash", name, System.currentTimeMillis())).getId();
    }

    private UUID createSong(UUID ownerId, String title) {
        UUID id = UUID.randomUUID();
        songs.save(ownerId, id, new SongRequest(title, null, "G", "[G]" + title));
        return id;
    }
}