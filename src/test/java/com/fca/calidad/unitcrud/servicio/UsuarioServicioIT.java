package com.fca.calidad.unitcrud.servicio;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;

import org.dbunit.Assertion;
import org.dbunit.DBTestCase;
import org.dbunit.PropertiesBasedJdbcDatabaseTester;
import org.dbunit.database.DatabaseConnection;
import org.dbunit.database.IDatabaseConnection;
import org.dbunit.dataset.IDataSet;
import org.dbunit.dataset.ITable;
import org.dbunit.dataset.xml.FlatXmlDataSetBuilder;
import org.dbunit.operation.DatabaseOperation;

import com.fca.calidad.unitcrud.dao.DAOUsuarioMySQL;
import com.fca.calidad.unitcrud.modelo.Usuario;

/**
 * Prueba de integración de UsuarioServicio contra MySQL real.
 *
 * Hereda de DBTestCase (JUnit 4), que antes de cada test:
 * 1. Ejecuta CLEAN_INSERT → trunca la tabla y carga dataset-usuario.xml
 * 2. Ejecuta el método @Test
 * 3. Restaura el estado (tearDown)
 *
 * Requisitos:
 * - MySQL corriendo en localhost:3307
 * - BD: calidadSoftware26
 * - Tabla: Usuario (id INT AUTO_INCREMENT, nombre, email, password)
 * - Credenciales: root / 123456
 */
public class UsuarioServicioIT extends DBTestCase {

    // ── Configuración de conexión ──────────────────────────────────────────────
    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String URL = "jdbc:mysql://localhost:3307/calidadSoftware26";
    private static final String USER = "root";
    private static final String PASSWORD = "123456";

    // ── Objetos bajo prueba ────────────────────────────────────────────────────
    private UsuarioServicio servicio;

    // ── Constructor: registra las propiedades JDBC para DBUnit ─────────────────
    public UsuarioServicioIT(String name) {
        super(name);
        System.setProperty(
                PropertiesBasedJdbcDatabaseTester.DBUNIT_DRIVER_CLASS, DRIVER);
        System.setProperty(
                PropertiesBasedJdbcDatabaseTester.DBUNIT_CONNECTION_URL, URL);
        System.setProperty(
                PropertiesBasedJdbcDatabaseTester.DBUNIT_USERNAME, USER);
        System.setProperty(
                PropertiesBasedJdbcDatabaseTester.DBUNIT_PASSWORD, PASSWORD);
    }

    // ── Método auxiliar: carga un dataset XML desde src/test/resources ────────
    private IDataSet cargarDataSet(String nombreArchivo) throws Exception {
        InputStream is = getClass()
                .getClassLoader()
                .getResourceAsStream(nombreArchivo);
        return new FlatXmlDataSetBuilder().build(is);
    }

    // ── Dataset semilla cargado antes de cada test ─────────────────────────────
    @Override
    protected IDataSet getDataSet() throws Exception {
        return cargarDataSet("dataset-usuario.xml");
    }

    // ── CLEAN_INSERT: limpia la tabla e inserta el dataset antes de cada test ──
    @Override
    protected DatabaseOperation getSetUpOperation() {
        return DatabaseOperation.CLEAN_INSERT;
    }

    // ── NONE: no restaura nada al terminar (el setUp del siguiente test limpia) ─
    @Override
    protected DatabaseOperation getTearDownOperation() {
        return DatabaseOperation.DELETE_ALL;
    }

    // ── setUp: instancia el servicio con un DAO real ───────────────────────────
    @Override
    protected void setUp() throws Exception {
        super.setUp(); // ← DBUnit carga el dataset aquí
        servicio = new UsuarioServicio(new DAOUsuarioMySQL());
    }

    // ── Método auxiliar: obtiene una conexión fresca ───────────────────────────
    private IDatabaseConnection getDBUnitConnection() throws Exception {
        Class.forName(DRIVER);
        Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
        return new DatabaseConnection(conn);
    }

    // ── Método auxiliar: cuenta los registros reales en la tabla Usuario ───────
    private int contarUsuariosEnBD() throws Exception {
        IDatabaseConnection dbConn = getDBUnitConnection();
        try {
            IDataSet dbDataSet = dbConn.createDataSet();
            ITable tabla = dbDataSet.getTable("Usuario");
            return tabla.getRowCount();
        } finally {
            dbConn.close();
        }
    }

    // ── Método auxiliar: compara la tabla Usuario real con un XML esperado ────
    private void assertTablaUsuarioIgualA(String xmlEsperado, String... columnasIgnoradas) throws Exception {
        IDatabaseConnection dbConn = getDBUnitConnection();
        try {
            ITable tablaReal = dbConn.createDataSet().getTable("Usuario");
            ITable tablaEsperada = cargarDataSet(xmlEsperado).getTable("Usuario");

            if (columnasIgnoradas.length > 0) {
                Assertion.assertEqualsIgnoreCols(tablaEsperada, tablaReal, columnasIgnoradas);
            } else {
                Assertion.assertEquals(tablaEsperada, tablaReal);
            }
        } finally {
            dbConn.close();
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // TESTS
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Camino feliz: crear un usuario con datos válidos y email nuevo.
     * El registro debe aparecer en la BD con id asignado.
     */
    public void testCreateUser_camimoFeliz() throws Exception {

        // Arrange
        String nombre = "Luis Mendoza";
        String email = "luis@example.com";
        String password = "password99";

        // Act
        Usuario creado = servicio.createUser(nombre, email, password);

        // Assert: el objeto retornado tiene los datos correctos
        assertNotNull("El usuario creado no debe ser null", creado);
        assertTrue("El id debe ser mayor que 0", creado.getId() > 0);
        assertEquals("El nombre debe coincidir", nombre, creado.getNombre());
        assertEquals("El email debe coincidir", email, creado.getEmail());
        assertEquals("El password debe coincidir", password, creado.getPassword());

        // Assert: compara la tabla real contra expected-create.xml (ignorando id
        // AUTO_INCREMENT)
        assertTablaUsuarioIgualA("expected-create.xml", "id");
    }

    /**
     * Correo duplicado: si el email ya existe en la BD,
     * createUser debe retornar el usuario existente sin insertar uno nuevo.
     */
    public void testCreateUser_emailDuplicado() throws Exception {

        // Arrange: "ana@example.com" ya está en el dataset semilla
        String nombre = "Otra Ana";
        String email = "ana@example.com";
        String password = "otrapass99";

        // Act
        Usuario resultado = servicio.createUser(nombre, email, password);

        // Assert: retorna el usuario existente (no null)
        assertNotNull("Debe retornar el usuario existente", resultado);
        assertEquals("El email debe ser el ya registrado", email, resultado.getEmail());

        // Assert: la BD sigue teniendo exactamente 2 usuarios (no se duplicó)
        assertEquals("No debe haberse insertado un duplicado", 2, contarUsuariosEnBD());
    }

    /**
     * Find All: retorna todos los usuarios almacenados en la BD.
     */
    public void testFindAllUsers() throws Exception {

        // Act
        List<Usuario> usuarios = servicio.findAllUsers();

        // Assert: coincide con los 2 usuarios del dataset semilla
        assertNotNull("La lista no debe ser null", usuarios);
        assertEquals("Debe retornar los 2 usuarios de la BD", 2, usuarios.size());
        assertEquals("El primer usuario debe ser Ana López", "Ana López", usuarios.get(0).getNombre());
        assertEquals("El segundo usuario debe ser Carlos Ruiz", "Carlos Ruiz", usuarios.get(1).getNombre());
    }

    /**
     * Update (camino feliz): actualiza nombre y password de un usuario existente
     * y verifica que los cambios persisten en la BD.
     */
    public void testUpdateUser_caminoFeliz() throws Exception {

        // Arrange: usuario id=1 existe en el dataset ("Ana López", "ana@example.com",
        // "pass1234")
        String nuevoNombre = "Ana Maria Lopez";
        String nuevoPassword = "nuevaClave99";
        Usuario datosNuevos = new Usuario(nuevoNombre, "ana@example.com", nuevoPassword, 1);

        // Act
        Usuario actualizado = servicio.updateUser(datosNuevos);

        // Assert: objeto retornado refleja los cambios
        assertNotNull("El usuario actualizado no debe ser null", actualizado);
        assertEquals("El id debe mantenerse", 1, actualizado.getId());
        assertEquals("El nombre debe haberse actualizado", nuevoNombre, actualizado.getNombre());
        assertEquals("El password debe haberse actualizado", nuevoPassword, actualizado.getPassword());

        // Assert: verificar directamente contra expected-update.xml mediante DBUnit
        assertTablaUsuarioIgualA("expected-update.xml");
    }

    /**
     * Update (usuario inexistente): si el id no existe en la BD,
     * updateUser debe lanzar IllegalArgumentException.
     */
    public void testUpdateUser_usuarioNoExiste() throws Exception {

        // Arrange
        Usuario inexistente = new Usuario("Fantasma", "noexiste@example.com", "clave1234", 999);

        // Act & Assert
        try {
            servicio.updateUser(inexistente);
            fail("Debió lanzar IllegalArgumentException cuando el id no existe");
        } catch (IllegalArgumentException e) {
            assertTrue("El mensaje debe indicar el id inexistente",
                    e.getMessage().contains("999"));
        }
    }

    /**
     * Delete (camino feliz): elimina un usuario existente por id
     * y verifica que ya no está en la BD.
     */
    public void testDeleteUser_caminoFeliz() throws Exception {

        // Act: eliminar al usuario con id=1 (Ana López)
        boolean eliminado = servicio.deleteUser(1);

        // Assert
        assertTrue("deleteUser debe retornar true al eliminar un usuario existente", eliminado);
        assertNull("El usuario eliminado no debe encontrarse por id", servicio.findUserById(1));
        assertTablaUsuarioIgualA("expected-delete.xml");
    }

    /**
     * Delete (usuario inexistente): si el id no existe en la BD,
     * deleteUser debe retornar false sin alterar los registros.
     */
    public void testDeleteUser_usuarioNoExiste() throws Exception {

        // Act
        boolean eliminado = servicio.deleteUser(999);

        // Assert
        assertFalse("deleteUser debe retornar false si el usuario no existe", eliminado);
        assertEquals("Deben seguir los 2 usuarios en la BD", 2, contarUsuariosEnBD());
    }
}
