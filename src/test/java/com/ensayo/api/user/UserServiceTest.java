package com.ensayo.api.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ensayo.api.TestcontainersConfiguration;
import com.ensayo.api.auth.AuthService;
import com.ensayo.api.auth.RegisterRequest;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class UserServiceTest {

    @Autowired
    private UserService service;

    @Autowired
    private AuthService auth;

    @Autowired
    private UserRepository users;

    @Test
    void registrarseConNombreEInstrumentosLosGuarda() {
        auth.register(new RegisterRequest("ana@example.com", "supersecreta",
                "Ana López", Set.of(Instrument.VOZ, Instrument.GUITARRA)));

        User ana = users.findByEmail("ana@example.com").orElseThrow();
        assertThat(ana.getDisplayName()).isEqualTo("Ana López");
        assertThat(ana.getInstruments()).containsExactlyInAnyOrder(Instrument.VOZ, Instrument.GUITARRA);
    }

    @Test
    void sinNombreSeUsaLoDeAntesDeLaArroba() {
        auth.register(new RegisterRequest("pedro.bajo@example.com", "supersecreta"));

        assertThat(users.findByEmail("pedro.bajo@example.com").orElseThrow().getDisplayName())
                .isEqualTo("pedro.bajo");
    }

    @Test
    void actualizarPerfilCambiaNombreEInstrumentos() {
        UUID id = createUser("luis@example.com", "Luis");

        ProfileResponse updated = service.updateProfile(id,
                new ProfileRequest("  Luis Batería ", Set.of(Instrument.BATERIA)));

        assertThat(updated.displayName()).isEqualTo("Luis Batería");
        assertThat(updated.instruments()).containsExactly(Instrument.BATERIA);
        assertThat(service.profile(id).email()).isEqualTo("luis@example.com");
    }

    @Test
    void buscarPorNombreNoDistingueMayusculasYNoTeIncluyeATi() {
        UUID yo = createUser("yo@example.com", "Carlos Guitarra");
        createUser("carla@example.com", "Carla Voz");
        createUser("pepe@example.com", "Pepe");

        assertThat(service.search(yo, "CAR"))
                .extracting(UserSummary::displayName)
                .containsExactly("Carla Voz");
        // Muy corto: no busca nada
        assertThat(service.search(yo, "c")).isEmpty();
    }

    @Test
    void buscarPorEmailSoloEncuentraElExactoYNoLoEnseniaEntero() {
        UUID yo = createUser("yo@example.com", "Yo");
        createUser("carla@example.com", "Carla");

        assertThat(service.search(yo, "Carla@Example.com"))
                .extracting(UserSummary::maskedEmail)
                .containsExactly("ca***@example.com");
        // Un trozo de email no sirve: así no se pueden sacar listas de correos
        assertThat(service.search(yo, "@example.com")).isEmpty();
    }

    @Test
    void enmascararEmail() {
        assertThat(UserSummary.mask("carpio@gmail.com")).isEqualTo("ca***@gmail.com");
        assertThat(UserSummary.mask("ab@x.com")).isEqualTo("a***@x.com");
        assertThat(UserSummary.mask("a@x.com")).isEqualTo("***@x.com");
    }

    // ---------- Guía 25: avatar, bio y ciudad ----------

    @Test
    void guardarAvatarBioYCiudad() {
        UUID id = createUser("ana@example.com", "Ana");

        ProfileResponse updated = service.updateProfile(id, new ProfileRequest(
                "Ana", Set.of(Instrument.VOZ), "micro", "  Canto en el coro del barrio \n", " Sevilla "));

        // "micro" en minúsculas también vale; los espacios sobrantes se quitan
        assertThat(updated.avatar()).isEqualTo(Avatar.MICRO);
        assertThat(updated.bio()).isEqualTo("Canto en el coro del barrio");
        assertThat(updated.city()).isEqualTo("Sevilla");
        assertThat(service.profile(id).avatar()).isEqualTo(Avatar.MICRO);
    }

    @Test
    void laAppViejaNoBorraElAvatarNiLaBio() {
        UUID id = createUser("ana@example.com", "Ana");
        service.updateProfile(id, new ProfileRequest("Ana", Set.of(), "PIANO", "Teclista", "Madrid"));

        // La app vieja solo manda nombre e instrumentos (avatar, bio y city llegan como null)
        ProfileResponse updated = service.updateProfile(id, new ProfileRequest("Ana Teclas", Set.of()));

        assertThat(updated.displayName()).isEqualTo("Ana Teclas");
        assertThat(updated.avatar()).isEqualTo(Avatar.PIANO);
        assertThat(updated.bio()).isEqualTo("Teclista");
        assertThat(updated.city()).isEqualTo("Madrid");
    }

    @Test
    void textoVacioBorraAvatarBioYCiudad() {
        UUID id = createUser("ana@example.com", "Ana");
        service.updateProfile(id, new ProfileRequest("Ana", Set.of(), "PIANO", "Teclista", "Madrid"));

        ProfileResponse updated = service.updateProfile(id, new ProfileRequest("Ana", Set.of(), "", "   ", ""));

        assertThat(updated.avatar()).isNull();
        assertThat(updated.bio()).isNull();
        assertThat(updated.city()).isNull();
    }

    @Test
    void unAvatarQueNoEstaEnLaListaDaError() {
        UUID id = createUser("ana@example.com", "Ana");

        assertThatThrownBy(() -> service.updateProfile(id,
                new ProfileRequest("Ana", Set.of(), "DRAGON", null, null)))
                .isInstanceOf(InvalidProfileException.class);
    }

    @Test
    void elBuscadorDevuelveAvatarYCiudad() {
        UUID yo = createUser("yo@example.com", "Yo");
        UUID carla = createUser("carla@example.com", "Carla");
        service.updateProfile(carla, new ProfileRequest("Carla", Set.of(), "ESTRELLA", "Bajista", "Cádiz"));

        UserSummary found = service.search(yo, "carla").getFirst();

        assertThat(found.avatar()).isEqualTo(Avatar.ESTRELLA);
        assertThat(found.city()).isEqualTo("Cádiz");
        assertThat(found.bio()).isEqualTo("Bajista");
    }

    private UUID createUser(String email, String name) {
        return users.save(new User(UUID.randomUUID(), email, "hash", name, System.currentTimeMillis())).getId();
    }
}