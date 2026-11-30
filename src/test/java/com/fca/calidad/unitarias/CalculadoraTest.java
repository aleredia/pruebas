package com.fca.calidad.unitarias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

public class CalculadoraTest {

    // ─── PRUEBAS DEL MÉTODO SUMA ───────────────────────────────────────────────

    @Test // Indica que este método es una prueba
    void testSuma_numerosPositivos() {
        // Arrange
        Calculadora calculadora = new Calculadora();
        // Act
        double resultado = calculadora.suma(5.0, 3.0);
        // Assert
        assertThat(resultado).isCloseTo(8.0, within(0.001));
    }

    @Test
    void testSuma_numerosNegativos() {
        // Arrange
        Calculadora calculadora = new Calculadora();
        // Act
        double resultado = calculadora.suma(-4.0, -6.0);
        // Assert
        assertThat(resultado).isCloseTo(-10.0, within(0.001));
    }

    @Test
    void testSuma_positivoConNegativo() {
        // Arrange
        Calculadora calculadora = new Calculadora();
        // Act
        double resultado = calculadora.suma(10.0, -3.0);
        // Assert
        assertThat(resultado).isCloseTo(7.0, within(0.001));
    }

    @Test
    void testSuma_conCero() {
        // Arrange
        Calculadora calculadora = new Calculadora();
        // Act
        double resultado = calculadora.suma(7.0, 0.0);
        // Assert — sumar cero no debe cambiar el valor
        assertThat(resultado).isCloseTo(7.0, within(0.001));
    }

    @Test
    void testSuma_ambosEnCero() {
        // Arrange
        Calculadora calculadora = new Calculadora();
        // Act
        double resultado = calculadora.suma(0.0, 0.0);
        // Assert
        assertThat(resultado).isCloseTo(0.0, within(0.001));
    }

    @Test
    void testSuma_numerosDecimales() {
        // Arrange
        Calculadora calculadora = new Calculadora();
        // Act
        double resultado = calculadora.suma(1.5, 2.3);
        // Assert
        assertThat(resultado).isCloseTo(3.8, within(0.001));
    }

    @Test
    void testSuma_resultadoEsPositivo() {
        // Arrange
        Calculadora calculadora = new Calculadora();
        // Act
        double resultado = calculadora.suma(3.0, 4.0);
        // Assert — el resultado debe ser positivo y mayor que cada operando
        assertThat(resultado)
                .isPositive()
                .isGreaterThan(3.0)
                .isGreaterThan(4.0);
    }

    @ParameterizedTest(name = "{0} + {1} = {2}")
    @CsvSource({
            "1.0,  2.0,  3.0",
            "0.0,  0.0,  0.0",
            "-5.0, 5.0,  0.0",
            "100.0, 200.0, 300.0",
            "-3.5, -1.5, -5.0"
    })
    void testSuma_variosEscenarios(double op1, double op2, double esperado) {
        // Arrange
        Calculadora calculadora = new Calculadora();
        // Act
        double resultado = calculadora.suma(op1, op2);
        // Assert
        assertThat(resultado).isCloseTo(esperado, within(0.001));
    }

    // ─── PRUEBAS DE LOS DEMÁS MÉTODOS ─────────────────────────────────────────

    @Test
    public void testResta() {
        // 1. Arrange
        Calculadora calculadora = new Calculadora();
        double operador1 = 10.0;
        double operador2 = 4.0;
        double resultadoEsperado = 6.0;

        // 2. Act
        double resultadoObtenido = calculadora.resta(operador1, operador2);

        // 3. Assert
        assertThat(resultadoObtenido).isCloseTo(resultadoEsperado, within(0.001));
    }

    @Test
    public void testDivide() {
        // 1. Arrange
        Calculadora calculadora = new Calculadora();
        double operador1 = 9.0;
        double operador2 = 3.0;
        double resultadoEsperado = 3.0;

        // 2. Act
        double resultadoObtenido = calculadora.divide(operador1, operador2);

        // 3. Assert
        assertThat(resultadoObtenido).isCloseTo(resultadoEsperado, within(0.001));
    }

    @Test
    public void testMultiplica() {
        // 1. Arrange
        Calculadora calculadora = new Calculadora();
        double operador1 = 4.0;
        double operador2 = 5.0;
        double resultadoEsperado = 20.0;

        // 2. Act
        double resultadoObtenido = calculadora.multiplica(operador1, operador2);

        // 3. Assert
        assertThat(resultadoObtenido).isCloseTo(resultadoEsperado, within(0.001));
    }
}
