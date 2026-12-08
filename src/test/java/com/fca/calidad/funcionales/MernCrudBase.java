package com.fca.calidad.funcionales;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Clase base con la configuración de Selenium 4.54.0 y helpers compartidos
 * para las pruebas funcionales E2E en https://mern-crud-mpfr.onrender.com/
 */
public abstract class MernCrudBase {

    protected static final String BASE_URL = "https://mern-crud-mpfr.onrender.com/";
    protected static final Duration TIMEOUT = Duration.ofSeconds(60);

    protected WebDriver driver;
    protected WebDriverWait wait;

    // ── Selectores verificados de la aplicación (Semantic UI React) ──────────
    protected static final By BTN_ADD_NEW = By.xpath("//button[normalize-space()='Add New']");
    protected static final By MODAL_ACTIVO = By.cssSelector("div.ui.tiny.modal.transition.visible.active");
    protected static final By MODAL_HEADER = By.cssSelector("div.ui.tiny.modal.transition.visible.active > div.header");
    protected static final By BTN_CERRAR_MODAL = By.cssSelector("div.ui.tiny.modal.transition.visible.active i.close.icon");

    protected static final By INPUT_NAME = By.cssSelector("form.ui.form input[name='name']");
    protected static final By INPUT_EMAIL = By.cssSelector("form.ui.form input[name='email']");
    protected static final By INPUT_AGE = By.cssSelector("form.ui.form input[name='age']");
    protected static final By DROPDOWN_GENDER = By.cssSelector("form.ui.form div.ui.selection.dropdown[role='listbox']");

    protected static final By BTN_SUBMIT_ADD = By.cssSelector("form.ui.form button.ui.green.right.floated.button");
    protected static final By BTN_SUBMIT_SAVE = By.cssSelector("form.ui.form button.ui.blue.right.floated.button");
    protected static final By BTN_CONFIRM_DELETE = By.cssSelector("div.ui.tiny.modal.transition.visible.active div.actions > button.ui.red.button");

    protected static final By ALERTA_EXITO = By.cssSelector("form.ui.success.form div.ui.green.success.message");
    protected static final By ALERTA_ADVERTENCIA = By.cssSelector("form.ui.warning.form div.ui.yellow.warning.message");
    protected static final By TABLA_USUARIOS = By.cssSelector("table.ui.single.line.table");

    @BeforeEach
    void setUp() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized");
        // Descomenta la siguiente línea si deseas ejecutar sin interfaz gráfica:
        // options.addArguments("--headless=new");

        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, TIMEOUT);

        driver.get(BASE_URL);
        // Esperar a que cargue la tabla y el botón Add New (Render puede tardar al despertar)
        wait.until(ExpectedConditions.elementToBeClickable(BTN_ADD_NEW));
        wait.until(ExpectedConditions.visibilityOfElementLocated(TABLA_USUARIOS));
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    protected String generarEmailUnico() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        return "selenium_" + sufijo + "@correo.com";
    }

    protected void abrirModalCrearUsuario() {
        wait.until(ExpectedConditions.elementToBeClickable(BTN_ADD_NEW)).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(MODAL_ACTIVO));
    }

    protected void reemplazarTexto(WebElement campo, String nuevoTexto) {
        campo.clear();
        String valorRestante = campo.getAttribute("value");
        if (valorRestante != null && !valorRestante.isEmpty()) {
            campo.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        }
        campo.sendKeys(nuevoTexto);
    }

    protected void seleccionarGenero(String genero) {
        // El campo Gender es un dropdown de Semantic UI (div[role="listbox"]), no un <select> nativo
        driver.findElement(DROPDOWN_GENDER).click();
        By opcionGenero = By.xpath(
                "//div[contains(@class,'visible') and contains(@class,'menu')]"
                        + "//div[@role='option'][.//span[normalize-space()='" + genero + "']]");
        wait.until(ExpectedConditions.elementToBeClickable(opcionGenero)).click();
    }

    protected void llenarFormulario(String nombre, String email, String edad, String genero) {
        WebElement campoNombre = wait.until(ExpectedConditions.visibilityOfElementLocated(INPUT_NAME));
        reemplazarTexto(campoNombre, nombre);
        reemplazarTexto(driver.findElement(INPUT_EMAIL), email);
        reemplazarTexto(driver.findElement(INPUT_AGE), edad);
        seleccionarGenero(genero);
    }

    protected void llenarYEnviarCrear(String nombre, String email, String edad, String genero) {
        llenarFormulario(nombre, email, edad, genero);
        driver.findElement(BTN_SUBMIT_ADD).click();
    }

    protected void registrarUsuarioDePrueba(String nombre, String email, String edad, String genero) {
        abrirModalCrearUsuario();
        llenarYEnviarCrear(nombre, email, edad, genero);
        wait.until(ExpectedConditions.visibilityOfElementLocated(ALERTA_EXITO));
        cerrarModal();
        wait.until(d -> contarFilasPorEmail(email) == 1);
    }

    protected void cerrarModal() {
        wait.until(ExpectedConditions.elementToBeClickable(BTN_CERRAR_MODAL)).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(MODAL_ACTIVO));
    }

    protected WebElement buscarFilaPorEmail(String email) {
        By filaLocator = By.xpath(
                "//table[contains(@class,'single') and contains(@class,'table')]"
                        + "//tbody/tr[td[2][normalize-space()='" + email + "']]");
        return wait.until(ExpectedConditions.visibilityOfElementLocated(filaLocator));
    }

    protected long contarFilasPorEmail(String email) {
        List<WebElement> celdasEmail = driver.findElements(
                By.cssSelector("table.ui.single.line.table tbody tr td:nth-child(2)"));
        return celdasEmail.stream()
                .filter(celda -> email.equalsIgnoreCase(celda.getText().trim()))
                .count();
    }
}
