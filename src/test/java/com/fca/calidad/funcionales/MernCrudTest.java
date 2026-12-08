package com.fca.calidad.funcionales;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Pruebas funcionales E2E con Selenium 4.54.0 sobre https://mern-crud-mpfr.onrender.com/
 *
 * Orden de ejecución sobre el mismo usuario de prueba (creado al inicio y eliminado al final):
 * 1. createUser (camino feliz)
 * 2. createUser_correoYaRegistrado (camino no feliz con el correo recién creado)
 * 3. updateUser (edita nombre, correo, edad y género del mismo usuario)
 * 4. updateUser_formatoCorreoInvalido (camino no feliz con formato de correo inválido)
 * 5. findUser (recarga la página y verifica que el usuario editado exista con todos sus datos)
 * 6. deleteUser (elimina al mismo usuario para no dejar datos residuales)
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MernCrudTest {

    private static final String BASE_URL = "https://mern-crud-mpfr.onrender.com/";
    private static final Duration TIMEOUT = Duration.ofSeconds(60);

    private WebDriver driver;
    private WebDriverWait wait;

    // ── Estado compartido del usuario único usado en todo el ciclo ────────────
    private String nombreActual;
    private String emailActual;
    private String edadActual;
    private String generoTablaActual;

    // ── Selectores verificados de la aplicación (Semantic UI React) ──────────
    private static final By BTN_ADD_NEW = By.xpath("//button[normalize-space()='Add New']");
    private static final By MODAL_ACTIVO = By.cssSelector("div.ui.tiny.modal.transition.visible.active");
    private static final By MODAL_HEADER = By.cssSelector("div.ui.tiny.modal.transition.visible.active > div.header");
    private static final By BTN_CERRAR_MODAL = By.cssSelector("div.ui.tiny.modal.transition.visible.active i.close.icon");

    private static final By INPUT_NAME = By.cssSelector("form.ui.form input[name='name']");
    private static final By INPUT_EMAIL = By.cssSelector("form.ui.form input[name='email']");
    private static final By INPUT_AGE = By.cssSelector("form.ui.form input[name='age']");
    private static final By DROPDOWN_GENDER = By.cssSelector("form.ui.form div.ui.selection.dropdown[role='listbox']");

    private static final By BTN_SUBMIT_ADD = By.cssSelector("form.ui.form button.ui.green.right.floated.button");
    private static final By BTN_SUBMIT_SAVE = By.cssSelector("form.ui.form button.ui.blue.right.floated.button");
    private static final By BTN_CONFIRM_DELETE = By.cssSelector("div.ui.tiny.modal.transition.visible.active div.actions > button.ui.red.button");

    private static final By ALERTA_EXITO = By.cssSelector("form.ui.success.form div.ui.green.success.message");
    private static final By ALERTA_ADVERTENCIA = By.cssSelector("form.ui.warning.form div.ui.yellow.warning.message");
    private static final By TABLA_USUARIOS = By.cssSelector("table.ui.single.line.table");

    @BeforeAll
    void setUp() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized");
        // Descomenta la siguiente línea si deseas ejecutar sin interfaz gráfica:
        // options.addArguments("--headless=new");

        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, TIMEOUT);

        driver.get(BASE_URL);
        esperarCargaTabla();
    }

    @AfterAll
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    // ── Helpers compartidos ───────────────────────────────────────────────────

    private void esperarCargaTabla() {
        wait.until(ExpectedConditions.elementToBeClickable(BTN_ADD_NEW));
        wait.until(ExpectedConditions.visibilityOfElementLocated(TABLA_USUARIOS));
    }

    private String generarEmailUnico() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        return "selenium_" + sufijo + "@correo.com";
    }

    private void abrirModalCrearUsuario() {
        wait.until(ExpectedConditions.elementToBeClickable(BTN_ADD_NEW)).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(MODAL_ACTIVO));
    }

    private void abrirModalEditarUsuario(String email) {
        WebElement fila = buscarFilaPorEmail(email);
        fila.findElement(By.cssSelector("button.ui.blue.button")).click();
        wait.until(ExpectedConditions.textToBePresentInElementLocated(MODAL_HEADER, "Edit User"));
        wait.until(d -> email.equals(d.findElement(INPUT_EMAIL).getAttribute("value")));
    }

    private void reemplazarTexto(WebElement campo, String nuevoTexto) {
        campo.clear();
        String valorRestante = campo.getAttribute("value");
        if (valorRestante != null && !valorRestante.isEmpty()) {
            campo.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        }
        campo.sendKeys(nuevoTexto);
    }

    private void seleccionarGenero(String genero) {
        driver.findElement(DROPDOWN_GENDER).click();
        By opcionGenero = By.xpath(
                "//div[contains(@class,'visible') and contains(@class,'menu')]"
                        + "//div[@role='option'][.//span[normalize-space()='" + genero + "']]");
        wait.until(ExpectedConditions.elementToBeClickable(opcionGenero)).click();
    }

    private void llenarFormulario(String nombre, String email, String edad, String genero) {
        WebElement campoNombre = wait.until(ExpectedConditions.visibilityOfElementLocated(INPUT_NAME));
        reemplazarTexto(campoNombre, nombre);
        reemplazarTexto(driver.findElement(INPUT_EMAIL), email);
        reemplazarTexto(driver.findElement(INPUT_AGE), edad);
        seleccionarGenero(genero);
    }

    private void cerrarModal() {
        wait.until(ExpectedConditions.elementToBeClickable(BTN_CERRAR_MODAL)).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(MODAL_ACTIVO));
    }

    private void verificarAlerta(By alertaLocator, String encabezadoEsperado) {
        WebElement alerta = wait.until(ExpectedConditions.visibilityOfElementLocated(alertaLocator));
        String encabezado = alerta.findElement(By.cssSelector("div.header")).getText().trim();
        assertThat(encabezado).isEqualTo(encabezadoEsperado);
        assertThat(alerta.getText())
                .contains(encabezadoEsperado)
                .isNotBlank();
    }

    private WebElement buscarFilaPorEmail(String email) {
        By filaLocator = By.xpath(
                "//table[contains(@class,'single') and contains(@class,'table')]"
                        + "//tbody/tr[td[2][normalize-space()='" + email + "']]");
        return wait.until(ExpectedConditions.visibilityOfElementLocated(filaLocator));
    }

    private long contarFilasPorEmail(String email) {
        List<WebElement> celdasEmail = driver.findElements(
                By.cssSelector("table.ui.single.line.table tbody tr td:nth-child(2)"));
        return celdasEmail.stream()
                .filter(celda -> email.equalsIgnoreCase(celda.getText().trim()))
                .count();
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PRUEBAS FUNCIONALES ORDENADAS: createUser -> updateUser -> findUser -> deleteUser
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * 1. Create User (camino feliz): crea un usuario nuevo con correo único.
     */
    @Test
    @Order(1)
    void createUser() {
        // Arrange
        nombreActual = "Ren Amamiya";
        emailActual = generarEmailUnico();
        edadActual = "25";
        String genero = "Male";
        generoTablaActual = "m";

        // Act
        abrirModalCrearUsuario();
        llenarFormulario(nombreActual, emailActual, edadActual, genero);
        driver.findElement(BTN_SUBMIT_ADD).click();

        // Assert: el formulario muestra la alerta verde de éxito ("Nice one!")
        verificarAlerta(ALERTA_EXITO, "Nice one!");

        cerrarModal();
        wait.until(d -> contarFilasPorEmail(emailActual) == 1);
        assertThat(contarFilasPorEmail(emailActual)).isEqualTo(1);
    }

    /**
     * 2. Create User (correo ya registrado): intenta crear otro usuario usando el
     * mismo correo recién creado en createUser.
     */
    @Test
    @Order(2)
    void createUser_correoYaRegistrado() {
        // Arrange & Act: intentar registrar otro usuario con el mismo emailActual
        abrirModalCrearUsuario();
        llenarFormulario("Usuario Duplicado", emailActual, "28", "Male");
        driver.findElement(BTN_SUBMIT_ADD).click();

        // Assert: el formulario muestra la alerta amarilla de advertencia ("Woah!")
        verificarAlerta(ALERTA_ADVERTENCIA, "Woah!");

        cerrarModal();
        assertThat(contarFilasPorEmail(emailActual)).isEqualTo(1);
    }

    /**
     * 3. Update User: edita nombre, correo, edad y género del mismo usuario creado en createUser.
     */
    @Test
    @Order(3)
    void updateUser() {
        // Arrange
        String emailAnterior = emailActual;
        String nuevoNombre = "Rennifer Amamiya";
        String nuevoEmail = generarEmailUnico();
        String nuevaEdad = "35";
        String nuevoGenero = "Female"; // En la tabla se renderiza como "f"

        // Act: abrir el modal Edit de la fila del usuario actual
        abrirModalEditarUsuario(emailAnterior);

        llenarFormulario(nuevoNombre, nuevoEmail, nuevaEdad, nuevoGenero);
        driver.findElement(BTN_SUBMIT_SAVE).click();

        // Assert: alerta verde ("Nice one!") y fila actualizada en la tabla
        verificarAlerta(ALERTA_EXITO, "Nice one!");

        cerrarModal();
        wait.until(d -> contarFilasPorEmail(nuevoEmail) == 1 && contarFilasPorEmail(emailAnterior) == 0);

        // Actualizar el estado compartido para las siguientes pruebas
        nombreActual = nuevoNombre;
        emailActual = nuevoEmail;
        edadActual = nuevaEdad;
        generoTablaActual = "f";
    }

    /**
     * 4. Update User (formato de correo inválido): intenta actualizar el correo
     * con un formato inválido y verifica que el navegador bloquee el envío
     * sin mostrar éxito ni alterar el usuario en la tabla.
     */
    @Test
    @Order(4)
    void updateUser_formatoCorreoInvalido() {
        // Arrange
        String correoInvalido = "correo-sin-arroba";
        abrirModalEditarUsuario(emailActual);

        WebElement campoEmail = driver.findElement(INPUT_EMAIL);
        reemplazarTexto(campoEmail, correoInvalido);

        // Act: intentar guardar con el correo inválido
        driver.findElement(BTN_SUBMIT_SAVE).click();

        // Assert: la validación HTML5 de <input type="email"> impide el envío
        Boolean esValido = (Boolean) ((JavascriptExecutor) driver)
                .executeScript("return arguments[0].checkValidity();", campoEmail);
        String mensajeValidacion = campoEmail.getAttribute("validationMessage");

        assertThat(esValido).isFalse();
        assertThat(mensajeValidacion).isNotBlank();
        assertThat(driver.findElement(MODAL_ACTIVO).isDisplayed()).isTrue();
        assertThat(driver.findElements(ALERTA_EXITO))
                .noneMatch(WebElement::isDisplayed);

        // Cerrar modal y confirmar que el usuario conserva su correo válido original
        cerrarModal();
        assertThat(contarFilasPorEmail(emailActual)).isEqualTo(1);
        assertThat(contarFilasPorEmail(correoInvalido)).isEqualTo(0);
    }

    /**
     * 5. Find User: recarga la página para consultar al backend real y verifica que
     * el usuario editado exista en la tabla y en el detalle individual con sus datos actualizados.
     */
    @Test
    @Order(5)
    void findUser() {
        // Act: recargar la aplicación para obtener los registros actuales desde el servidor
        driver.navigate().refresh();
        esperarCargaTabla();

        // Assert: verificar que el usuario editado exista en la tabla con todos sus datos
        assertThat(contarFilasPorEmail(emailActual)).isEqualTo(1);

        WebElement filaUsuario = buscarFilaPorEmail(emailActual);
        assertThat(filaUsuario.isDisplayed()).isTrue();

        List<WebElement> columnas = filaUsuario.findElements(By.tagName("td"));
        assertThat(columnas.get(0).getText().trim()).isEqualTo(nombreActual);
        assertThat(columnas.get(1).getText().trim()).isEqualTo(emailActual);
        assertThat(columnas.get(2).getText().trim()).isEqualTo(edadActual);
        assertThat(columnas.get(3).getText().trim()).isEqualTo(generoTablaActual);

        // Assert adicional: verificar que el detalle individual (GET /api/users/:id) también exista
        abrirModalEditarUsuario(emailActual);
        assertThat(driver.findElement(INPUT_NAME).getAttribute("value")).isEqualTo(nombreActual);
        assertThat(driver.findElement(INPUT_EMAIL).getAttribute("value")).isEqualTo(emailActual);
        assertThat(driver.findElement(INPUT_AGE).getAttribute("value")).isEqualTo(edadActual);
        cerrarModal();
    }

    /**
     * 6. Delete User: elimina al mismo usuario al final del flujo para no dejar
     * datos residuales en la aplicación.
     */
    @Test
    @Order(6)
    void deleteUser() {
        // Act: abrir modal Delete de la fila del usuario actual
        WebElement fila = buscarFilaPorEmail(emailActual);
        fila.findElement(By.cssSelector("button.ui.black.button")).click();

        wait.until(ExpectedConditions.textToBePresentInElementLocated(MODAL_HEADER, "Delete User"));
        WebElement mensajeConfirmacion = driver.findElement(
                By.cssSelector("div.ui.tiny.modal.transition.visible.active > div.content > p"));
        assertThat(mensajeConfirmacion.getText()).contains(nombreActual);

        // Confirmar eliminación con el botón rojo "Yes"
        wait.until(ExpectedConditions.elementToBeClickable(BTN_CONFIRM_DELETE)).click();

        // Assert: el modal se cierra automáticamente y el usuario desaparece de la tabla
        wait.until(ExpectedConditions.invisibilityOfElementLocated(MODAL_ACTIVO));
        wait.until(d -> contarFilasPorEmail(emailActual) == 0);

        assertThat(contarFilasPorEmail(emailActual)).isEqualTo(0);
    }
}
