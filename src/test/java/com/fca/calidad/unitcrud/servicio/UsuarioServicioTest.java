package com.fca.calidad.unitcrud.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fca.calidad.unitcrud.dao.IDAOUsuario;
import com.fca.calidad.unitcrud.modelo.Usuario;

@ExtendWith(MockitoExtension.class)
public class UsuarioServicioTest {

    @Mock
    private IDAOUsuario dao;

    @InjectMocks
    private UsuarioServicio servicio;

    // ── Base de datos en memoria simulada ─────────────────────────────────────
    private Map<String, Usuario> dbPorEmail;
    private AtomicInteger idCounter;

    @BeforeEach
    void setUp() {
        dbPorEmail  = new HashMap<>();
        idCounter   = new AtomicInteger(1);
    }

    // ── Camino feliz: createUser ───────────────────────────────────────────────

    /**
     * Dado un nombre, email y password válidos, y que el email NO existe aún,
     * createUser debe persistir el usuario y retornarlo con el id asignado.
     */
    @Test
    void createUser_camimoFeliz_retornaUsuarioConId() {

        // ── Arrange ──────────────────────────────────────────────────────────
        String nombre   = "Juan Pérez";
        String email    = "juan@example.com";
        String password = "segura123";

        // findUserByEmail: consulta si el email ya existe → no existe aún
        when(dao.findUserByEmail(email))
                .thenAnswer(invocation -> {
                    String emailBuscado = invocation.getArgument(0);
                    return dbPorEmail.get(emailBuscado);   // null = no existe
                });

        // save: guarda el usuario en el HashMap y devuelve el id generado
        when(dao.save(any(Usuario.class)))
                .thenAnswer(invocation -> {
                    Usuario u  = invocation.getArgument(0);
                    int     id = idCounter.getAndIncrement();
                    u.setId(id);
                    dbPorEmail.put(u.getEmail(), u);       // persiste en memoria
                    return id;
                });

        // ── Act ───────────────────────────────────────────────────────────────
        Usuario resultado = servicio.createUser(nombre, email, password);

        // ── Assert ────────────────────────────────────────────────────────────
        assertThat(resultado)
                .as("El resultado no debe ser null en el camino feliz")
                .isNotNull();

        assertThat(resultado.getId())
                .as("El id asignado debe ser mayor que 0")
                .isGreaterThan(0);

        assertThat(resultado.getNombre())
                .as("El nombre debe coincidir con el enviado")
                .isEqualTo(nombre);

        assertThat(resultado.getEmail())
                .as("El email debe coincidir con el enviado")
                .isEqualTo(email);

        assertThat(resultado.getPassword())
                .as("La password debe coincidir con la enviada")
                .isEqualTo(password);

        // Verificar que el usuario quedó registrado en la BD en memoria
        assertThat(dbPorEmail)
                .as("La BD en memoria debe contener el email registrado")
                .containsKey(email);

        assertThat(dbPorEmail.get(email).getId())
                .as("El id en BD debe coincidir con el del objeto retornado")
                .isEqualTo(resultado.getId());
    }

    // ── Correo ya registrado: createUser ──────────────────────────────────────

    /**
     * Dado que el email ya existe en la BD,
     * createUser debe retornar el usuario existente sin crear uno nuevo
     * ni llamar a dao.save().
     */
    @Test
    void createUser_emailYaExiste_retornaUsuarioExistente() {

        // ── Arrange ──────────────────────────────────────────────────────────
        String nombre   = "Juan Pérez";
        String email    = "juan@example.com";
        String password = "segura123";

        // Pre-poblar el HashMap: el correo ya está registrado
        Usuario usuarioExistente = new Usuario(nombre, email, password, 1);
        dbPorEmail.put(email, usuarioExistente);

        // findUserByEmail: el email ya existe → lo encuentra en el HashMap
        when(dao.findUserByEmail(email))
                .thenAnswer(invocation -> {
                    String emailBuscado = invocation.getArgument(0);
                    return dbPorEmail.get(emailBuscado);   // retorna el existente
                });

        // ── Act ───────────────────────────────────────────────────────────────
        Usuario resultado = servicio.createUser(nombre, email, password);

        // ── Assert ────────────────────────────────────────────────────────────

        // Debe retornar el usuario ya existente, no null
        assertThat(resultado)
                .as("Debe retornar el usuario existente, no null")
                .isNotNull();

        // El id debe ser el del usuario pre-existente (1), no uno nuevo
        assertThat(resultado.getId())
                .as("Debe retornar el id del usuario ya registrado")
                .isEqualTo(usuarioExistente.getId());

        // Los datos deben coincidir con el usuario pre-existente
        assertThat(resultado.getEmail())
                .as("El email debe ser el del usuario ya registrado")
                .isEqualTo(email);

        // La BD en memoria NO debe haber crecido (sigue con 1 usuario)
        assertThat(dbPorEmail)
                .as("La BD no debe tener más usuarios de los que ya había")
                .hasSize(1);
    }

    // ── Helper para buscar por id en el HashMap en memoria ────────────────────

    private Usuario buscarPorIdEnMemoria(int id) {
        return dbPorEmail.values().stream()
                .filter(u -> u.getId() == id)
                .findFirst()
                .orElse(null);
    }

    // ── Camino feliz: deleteUser ───────────────────────────────────────────────

    /**
     * Dado un id correspondiente a un usuario existente en la BD,
     * deleteUser debe eliminarlo mediante el DAO y retornar true.
     */
    @Test
    void deleteUser_caminoFeliz_eliminaUsuarioYRetornaTrue() {

        // ── Arrange ──────────────────────────────────────────────────────────
        int idExistente = 1;
        String email = "juan@example.com";
        Usuario usuarioExistente = new Usuario("Juan Pérez", email, "segura123", idExistente);
        dbPorEmail.put(email, usuarioExistente);

        when(dao.findById(idExistente))
                .thenAnswer(invocation -> buscarPorIdEnMemoria(invocation.getArgument(0)));

        when(dao.deleteById(idExistente))
                .thenAnswer(invocation -> {
                    int idAEliminar = invocation.getArgument(0);
                    return dbPorEmail.values().removeIf(u -> u.getId() == idAEliminar);
                });

        // ── Act ───────────────────────────────────────────────────────────────
        boolean resultado = servicio.deleteUser(idExistente);

        // ── Assert ────────────────────────────────────────────────────────────
        assertThat(resultado)
                .as("Debe retornar true al eliminar un usuario existente")
                .isTrue();

        assertThat(dbPorEmail)
                .as("El usuario debe haber sido eliminado de la BD en memoria")
                .doesNotContainKey(email)
                .isEmpty();

        verify(dao).findById(idExistente);
        verify(dao).deleteById(idExistente);
    }

    // ── Camino no feliz: deleteUser (usuario no existe) ───────────────────────

    /**
     * Dado un id que no corresponde a ningún usuario en la BD,
     * deleteUser debe retornar false sin invocar dao.deleteById().
     */
    @Test
    void deleteUser_usuarioNoExiste_retornaFalse() {

        // ── Arrange ──────────────────────────────────────────────────────────
        int idInexistente = 999;
        Usuario usuarioExistente = new Usuario("Juan Pérez", "juan@example.com", "segura123", 1);
        dbPorEmail.put(usuarioExistente.getEmail(), usuarioExistente);

        when(dao.findById(idInexistente))
                .thenAnswer(invocation -> buscarPorIdEnMemoria(invocation.getArgument(0)));

        // ── Act ───────────────────────────────────────────────────────────────
        boolean resultado = servicio.deleteUser(idInexistente);

        // ── Assert ────────────────────────────────────────────────────────────
        assertThat(resultado)
                .as("Debe retornar false cuando el usuario no existe")
                .isFalse();

        assertThat(dbPorEmail)
                .as("La BD en memoria no debe haber sufrido cambios")
                .hasSize(1);

        verify(dao).findById(idInexistente);
        verify(dao, never()).deleteById(anyInt());
    }

    // ── Camino feliz: updateUser (actualizar password) ────────────────────────

    /**
     * Dado un usuario existente y una nueva password válida (8 a 16 caracteres),
     * updateUser debe actualizar la password en la BD y retornar el usuario actualizado.
     */
    @Test
    void updateUser_actualizarPassword_caminoFeliz() {

        // ── Arrange ──────────────────────────────────────────────────────────
        int idExistente = 1;
        String nombreOriginal = "Juan Pérez";
        String email = "juan@example.com";
        String passwordNueva = "nuevaClave12";

        Usuario usuarioExistente = new Usuario(nombreOriginal, email, "anterior123", idExistente);
        dbPorEmail.put(email, usuarioExistente);

        when(dao.findById(idExistente))
                .thenAnswer(invocation -> buscarPorIdEnMemoria(invocation.getArgument(0)));

        when(dao.update(any(Usuario.class)))
                .thenAnswer(invocation -> {
                    Usuario u = invocation.getArgument(0);
                    dbPorEmail.put(u.getEmail(), u);
                    return u;
                });

        Usuario cambios = new Usuario(null, email, passwordNueva, idExistente);

        // ── Act ───────────────────────────────────────────────────────────────
        Usuario resultado = servicio.updateUser(cambios);

        // ── Assert ────────────────────────────────────────────────────────────
        assertThat(resultado)
                .as("El usuario actualizado no debe ser null")
                .isNotNull();

        assertThat(resultado.getId())
                .as("El id debe mantenerse igual")
                .isEqualTo(idExistente);

        assertThat(resultado.getNombre())
                .as("El nombre existente debe conservarse cuando no se envía uno nuevo")
                .isEqualTo(nombreOriginal);

        assertThat(resultado.getPassword())
                .as("La password debe haberse actualizado al nuevo valor")
                .isEqualTo(passwordNueva);

        assertThat(dbPorEmail.get(email).getPassword())
                .as("La password en la BD en memoria debe coincidir con la nueva")
                .isEqualTo(passwordNueva);

        verify(dao).findById(idExistente);
        verify(dao).update(any(Usuario.class));
    }

    // ── Camino no feliz: updateUser (actualizar password, usuario no existe) ──

    /**
     * Dado un id que no corresponde a ningún usuario en la BD,
     * updateUser debe lanzar IllegalArgumentException sin llamar a dao.update().
     */
    @Test
    void updateUser_actualizarPassword_usuarioNoExiste_lanzaExcepcion() {

        // ── Arrange ──────────────────────────────────────────────────────────
        int idInexistente = 999;
        String emailExistente = "juan@example.com";
        String passwordOriginal = "anterior123";
        dbPorEmail.put(emailExistente, new Usuario("Juan Pérez", emailExistente, passwordOriginal, 1));

        when(dao.findById(idInexistente))
                .thenAnswer(invocation -> buscarPorIdEnMemoria(invocation.getArgument(0)));

        Usuario cambios = new Usuario(null, "noexiste@example.com", "nuevaClave12", idInexistente);

        // ── Act & Assert ──────────────────────────────────────────────────────
        assertThatThrownBy(() -> servicio.updateUser(cambios))
                .as("Debe lanzar IllegalArgumentException cuando el usuario no existe")
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(String.valueOf(idInexistente));

        assertThat(dbPorEmail)
                .as("La BD en memoria no debe haber sufrido cambios")
                .hasSize(1);

        assertThat(dbPorEmail.get(emailExistente).getPassword())
                .as("La password del usuario existente debe permanecer intacta")
                .isEqualTo(passwordOriginal);

        verify(dao).findById(idInexistente);
        verify(dao, never()).update(any(Usuario.class));
    }

    // ── Buscar por email: findUserByEmail ─────────────────────────────────────

    /**
     * Dado un email registrado en la BD,
     * findUserByEmail debe retornar el usuario correspondiente.
     */
    @Test
    void findUserByEmail_caminoFeliz_retornaUsuario() {

        // ── Arrange ──────────────────────────────────────────────────────────
        String email = "juan@example.com";
        Usuario usuarioExistente = new Usuario("Juan Pérez", email, "segura123", 1);
        dbPorEmail.put(email, usuarioExistente);

        when(dao.findUserByEmail(email))
                .thenAnswer(invocation -> dbPorEmail.get(invocation.getArgument(0)));

        // ── Act ───────────────────────────────────────────────────────────────
        Usuario resultado = servicio.findUserByEmail(email);

        // ── Assert ────────────────────────────────────────────────────────────
        assertThat(resultado)
                .as("Debe encontrar y retornar el usuario registrado con ese email")
                .isNotNull();

        assertThat(resultado.getId()).isEqualTo(1);
        assertThat(resultado.getNombre()).isEqualTo("Juan Pérez");
        assertThat(resultado.getEmail()).isEqualTo(email);

        verify(dao).findUserByEmail(email);
    }

    /**
     * Dado un email que no existe en la BD,
     * findUserByEmail debe retornar null.
     */
    @Test
    void findUserByEmail_noExiste_retornaNull() {

        // ── Arrange ──────────────────────────────────────────────────────────
        String emailInexistente = "noexiste@example.com";
        dbPorEmail.put("juan@example.com", new Usuario("Juan Pérez", "juan@example.com", "segura123", 1));

        when(dao.findUserByEmail(emailInexistente))
                .thenAnswer(invocation -> dbPorEmail.get(invocation.getArgument(0)));

        // ── Act ───────────────────────────────────────────────────────────────
        Usuario resultado = servicio.findUserByEmail(emailInexistente);

        // ── Assert ────────────────────────────────────────────────────────────
        assertThat(resultado)
                .as("Debe retornar null si el email no está registrado")
                .isNull();

        verify(dao).findUserByEmail(emailInexistente);
    }

    // ── Buscar por id: findUserById ───────────────────────────────────────────

    /**
     * Dado un id existente en la BD,
     * findUserById debe retornar el usuario correspondiente.
     */
    @Test
    void findUserById_caminoFeliz_retornaUsuario() {

        // ── Arrange ──────────────────────────────────────────────────────────
        int idExistente = 1;
        String email = "juan@example.com";
        dbPorEmail.put(email, new Usuario("Juan Pérez", email, "segura123", idExistente));

        when(dao.findById(idExistente))
                .thenAnswer(invocation -> buscarPorIdEnMemoria(invocation.getArgument(0)));

        // ── Act ───────────────────────────────────────────────────────────────
        Usuario resultado = servicio.findUserById(idExistente);

        // ── Assert ────────────────────────────────────────────────────────────
        assertThat(resultado)
                .as("Debe encontrar y retornar el usuario con el id indicado")
                .isNotNull();

        assertThat(resultado.getId()).isEqualTo(idExistente);
        assertThat(resultado.getNombre()).isEqualTo("Juan Pérez");
        assertThat(resultado.getEmail()).isEqualTo(email);

        verify(dao).findById(idExistente);
    }

    /**
     * Dado un id que no existe en la BD,
     * findUserById debe retornar null.
     */
    @Test
    void findUserById_noExiste_retornaNull() {

        // ── Arrange ──────────────────────────────────────────────────────────
        int idInexistente = 999;
        dbPorEmail.put("juan@example.com", new Usuario("Juan Pérez", "juan@example.com", "segura123", 1));

        when(dao.findById(idInexistente))
                .thenAnswer(invocation -> buscarPorIdEnMemoria(invocation.getArgument(0)));

        // ── Act ───────────────────────────────────────────────────────────────
        Usuario resultado = servicio.findUserById(idInexistente);

        // ── Assert ────────────────────────────────────────────────────────────
        assertThat(resultado)
                .as("Debe retornar null cuando no existe ningún usuario con ese id")
                .isNull();

        verify(dao).findById(idInexistente);
    }

    // ── Buscar todos: findAllUsers ────────────────────────────────────────────

    /**
     * Cuando existen usuarios en la BD,
     * findAllUsers debe retornar la lista completa con todos ellos.
     */
    @Test
    void findAllUsers_caminoFeliz_retornaListaDeUsuarios() {

        // ── Arrange ──────────────────────────────────────────────────────────
        dbPorEmail.put("ana@example.com", new Usuario("Ana López", "ana@example.com", "pass1234", 1));
        dbPorEmail.put("carlos@example.com", new Usuario("Carlos Ruiz", "carlos@example.com", "claveSecreta", 2));

        when(dao.findAll())
                .thenAnswer(invocation -> new ArrayList<>(dbPorEmail.values()));

        // ── Act ───────────────────────────────────────────────────────────────
        List<Usuario> resultado = servicio.findAllUsers();

        // ── Assert ────────────────────────────────────────────────────────────
        assertThat(resultado)
                .as("Debe retornar todos los usuarios registrados en la BD en memoria")
                .hasSize(2)
                .extracting(Usuario::getEmail)
                .containsExactlyInAnyOrder("ana@example.com", "carlos@example.com");

        verify(dao).findAll();
    }

    /**
     * Cuando no hay usuarios en la BD (o el DAO retorna null),
     * findAllUsers debe retornar una lista vacía y nunca null.
     */
    @Test
    void findAllUsers_sinUsuarios_retornaListaVacia() {

        // ── Arrange ──────────────────────────────────────────────────────────
        when(dao.findAll())
                .thenAnswer(invocation -> new ArrayList<>(dbPorEmail.values()));

        // ── Act ───────────────────────────────────────────────────────────────
        List<Usuario> resultado = servicio.findAllUsers();

        // ── Assert ────────────────────────────────────────────────────────────
        assertThat(resultado)
                .as("Debe retornar una lista vacía cuando no hay registros")
                .isNotNull()
                .isEmpty();

        verify(dao).findAll();
    }

    @Test
    void findAllUsers_cuandoDaoRetornaNull_retornaListaVacia() {

        // ── Arrange ──────────────────────────────────────────────────────────
        when(dao.findAll())
                .thenAnswer(invocation -> null);

        // ── Act ───────────────────────────────────────────────────────────────
        List<Usuario> resultado = servicio.findAllUsers();

        // ── Assert ────────────────────────────────────────────────────────────
        assertThat(resultado)
                .as("Nunca debe retornar null aunque el DAO devuelva null")
                .isNotNull()
                .isEmpty();

        verify(dao).findAll();
    }
}
