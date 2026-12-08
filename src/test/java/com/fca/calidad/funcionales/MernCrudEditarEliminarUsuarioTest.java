package com.fca.calidad.funcionales;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * Pruebas funcionales E2E con Selenium 4.54.0 para los flujos
 * "Editar usuario" y "Eliminar usuario" en https://mern-crud-mpfr.onrender.com/
 */
public class MernCrudEditarEliminarUsuarioTest extends MernCrudBase {

    /**
     * Editar usuario existente: modifica nombre, correo, edad y género.
     * Verifica la alerta de éxito ("Nice one!") y que la fila en la tabla
     * muestre todos los nuevos valores actualizados.
     */
    @Test
    void editarUsuario_nombreEdadGeneroYCorreo() {
        // Arrange: crear un usuario previo para asegurarnos de no alterar registros ajenos
        String emailOriginal = generarEmailUnico();
        registrarUsuarioDePrueba("Nombre Inicial", emailOriginal, "22", "Male");

        String nuevoNombre = "Nombre Editado";
        String nuevoEmail = generarEmailUnico();
        String nuevaEdad = "35";
        String nuevoGenero = "Female"; // En la tabla se renderiza como "f"

        // Act: abrir el modal Edit de la fila del usuario recién creado
        WebElement filaOriginal = buscarFilaPorEmail(emailOriginal);
        filaOriginal.findElement(By.cssSelector("button.ui.blue.button")).click();

        wait.until(ExpectedConditions.textToBePresentInElementLocated(MODAL_HEADER, "Edit User"));
        // Esperar a que la petición GET /api/users/:id precargue los campos antes de editar
        wait.until(d -> {
            String valorActual = d.findElement(INPUT_EMAIL).getAttribute("value");
            return emailOriginal.equals(valorActual);
        });

        llenarFormulario(nuevoNombre, nuevoEmail, nuevaEdad, nuevoGenero);
        driver.findElement(BTN_SUBMIT_SAVE).click();

        // Assert: el modal muestra la alerta verde de éxito ("Nice one!")
        WebElement alerta = wait.until(ExpectedConditions.visibilityOfElementLocated(ALERTA_EXITO));
        String encabezado = alerta.findElement(By.cssSelector("div.header")).getText().trim();

        assertThat(encabezado).isEqualTo("Nice one!");
        assertThat(alerta.getText()).contains("Nice one!");

        // Cerrar modal (Edit no se cierra automáticamente) y validar datos actualizados en la tabla
        cerrarModal();
        wait.until(d -> contarFilasPorEmail(nuevoEmail) == 1 && contarFilasPorEmail(emailOriginal) == 0);

        WebElement filaActualizada = buscarFilaPorEmail(nuevoEmail);
        List<WebElement> columnas = filaActualizada.findElements(By.tagName("td"));

        assertThat(columnas.get(0).getText().trim()).isEqualTo(nuevoNombre);
        assertThat(columnas.get(1).getText().trim()).isEqualTo(nuevoEmail);
        assertThat(columnas.get(2).getText().trim()).isEqualTo(nuevaEdad);
        assertThat(columnas.get(3).getText().trim()).isEqualTo("f");
    }

    /**
     * Eliminar usuario existente: abre el modal de confirmación de borrado,
     * confirma con "Yes" y verifica que el modal se cierre y el usuario desaparezca de la tabla.
     */
    @Test
    void eliminarUsuario_existente() {
        // Arrange: crear un usuario previo para eliminarlo de forma segura
        String nombre = "Usuario A Eliminar";
        String email = generarEmailUnico();
        registrarUsuarioDePrueba(nombre, email, "40", "Do Not Disclose");

        // Act: abrir modal Delete de la fila del usuario
        WebElement fila = buscarFilaPorEmail(email);
        fila.findElement(By.cssSelector("button.ui.black.button")).click();

        wait.until(ExpectedConditions.textToBePresentInElementLocated(MODAL_HEADER, "Delete User"));
        WebElement mensajeConfirmacion = driver.findElement(
                By.cssSelector("div.ui.tiny.modal.transition.visible.active > div.content > p"));
        assertThat(mensajeConfirmacion.getText()).contains(nombre);

        // Confirmar eliminación con el botón rojo "Yes"
        wait.until(ExpectedConditions.elementToBeClickable(BTN_CONFIRM_DELETE)).click();

        // Assert: Delete cierra el modal automáticamente y remueve la fila de la tabla
        wait.until(ExpectedConditions.invisibilityOfElementLocated(MODAL_ACTIVO));
        wait.until(d -> contarFilasPorEmail(email) == 0);

        assertThat(contarFilasPorEmail(email)).isEqualTo(0);
    }
}
