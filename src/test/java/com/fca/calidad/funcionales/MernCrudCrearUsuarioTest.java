package com.fca.calidad.funcionales;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * Pruebas funcionales E2E con Selenium 4.54.0 para el flujo "Crear usuario"
 * en https://mern-crud-mpfr.onrender.com/
 */
public class MernCrudCrearUsuarioTest extends MernCrudBase {

    /**
     * Camino feliz: crear un usuario con datos válidos y un correo no registrado.
     * Verifica el mensaje de éxito en el modal y que el usuario aparezca en la tabla.
     */
    @Test
    void crearUsuario_caminoFeliz() {
        // Arrange
        String nombre = "Usuario Prueba";
        String email = generarEmailUnico();
        String edad = "25";
        String genero = "Male";

        // Act
        abrirModalCrearUsuario();
        llenarYEnviarCrear(nombre, email, edad, genero);

        // Assert: el formulario muestra la alerta verde de éxito ("Nice one!")
        WebElement alerta = wait.until(ExpectedConditions.visibilityOfElementLocated(ALERTA_EXITO));
        String encabezado = alerta.findElement(By.cssSelector("div.header")).getText().trim();

        assertThat(encabezado).isEqualTo("Nice one!");
        assertThat(alerta.getText()).contains("Nice one!");

        // Cerrar el modal y verificar que el nuevo usuario aparece en la tabla
        cerrarModal();
        wait.until(d -> contarFilasPorEmail(email) == 1);
        assertThat(contarFilasPorEmail(email)).isEqualTo(1);
    }

    /**
     * Correo ya registrado: intentar crear un usuario con un correo existente en la BD.
     * Verifica la alerta amarilla de advertencia ("Woah!") y que no se duplique en la tabla.
     */
    @Test
    void crearUsuario_correoYaRegistrado() {
        // Arrange: registrar primero un usuario válido para garantizar que el correo exista
        String emailExistente = generarEmailUnico();
        registrarUsuarioDePrueba("Usuario Original", emailExistente, "30", "Female");

        // Act: intentar registrar otro usuario con el mismo correo
        abrirModalCrearUsuario();
        llenarYEnviarCrear("Usuario Duplicado", emailExistente, "28", "Male");

        // Assert: el formulario muestra la alerta amarilla de advertencia ("Woah!")
        WebElement alerta = wait.until(ExpectedConditions.visibilityOfElementLocated(ALERTA_ADVERTENCIA));
        String encabezado = alerta.findElement(By.cssSelector("div.header")).getText().trim();

        assertThat(encabezado).isEqualTo("Woah!");
        assertThat(alerta.getText())
                .contains("Woah!")
                .isNotBlank();

        // Cerrar el modal y verificar que el correo sigue apareciendo solo una vez en la tabla
        cerrarModal();
        assertThat(contarFilasPorEmail(emailExistente)).isEqualTo(1);
    }
}
