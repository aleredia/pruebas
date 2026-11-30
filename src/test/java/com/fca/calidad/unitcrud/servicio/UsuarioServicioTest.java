package com.fca.calidad.unitcrud.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.HashMap;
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
}
