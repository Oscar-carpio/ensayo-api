package com.ensayo.api.user;

import static org.assertj.core.api.Assertions.assertThat;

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

    private UUID createUser(String email, String name) {
        return users.save(new User(UUID.randomUUID(), email, "hash", name, System.currentTimeMillis())).getId();
    }
}