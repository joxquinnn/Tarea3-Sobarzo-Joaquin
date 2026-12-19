package com.isoft.tdd;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PrestamoValidatorTest {

    private final PrestamoValidator validator = new PrestamoValidator();

    // --- Estructura general ---

    @Test
    void solicitudValidaDebeRetornarTrueSinErrores() {
        String cadena = "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17";
        ResultadoValidacion resultado = validator.validar(cadena);

        assertTrue(resultado.valido());
        assertTrue(resultado.errores().isEmpty());
    }

    @Test
    void cadenaConMenosDeCincoCamposDebeFallar() {
        String cadena = "INF-0042,20.345.678-6,estudiante,2026-11-10";
        ResultadoValidacion resultado = validator.validar(cadena);

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals("cadena", resultado.errores().get(0).campo());
        assertEquals("La cadena debe contener exactamente 5 campos", resultado.errores().get(0).mensaje());
    }

    @Test
    void cadenaConMasDeCincoCamposDebeFallar() {
        String cadena = "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17,extra";
        ResultadoValidacion resultado = validator.validar(cadena);

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals("cadena", resultado.errores().get(0).campo());
        assertEquals("La cadena debe contener exactamente 5 campos", resultado.errores().get(0).mensaje());
    }

    // --- Regla 1: codigo_libro ---

    @Test
    void codigoLibroConFormatoValidoEnCatalogoDebeSerValido() {
        ResultadoValidacion resultado = validator.validar("MAT-0107,20.345.678-6,estudiante,2026-11-10,2026-11-15");

        assertTrue(resultado.valido());
    }

    @Test
    void codigoLibroConFormatoInvalidoDebeFallar() {
        ResultadoValidacion resultado = validator.validar("inf-42,20.345.678-6,estudiante,2026-11-10,2026-11-15");

        assertFalse(resultado.valido());
        assertTrue(tieneError(resultado, "codigo_libro", "Formato de código no válido"));
    }

    @Test
    void codigoLibroNoEncontradoEnCatalogoDebeFallar() {
        ResultadoValidacion resultado = validator.validar("ZZZ-9999,20.345.678-6,estudiante,2026-11-10,2026-11-15");

        assertFalse(resultado.valido());
        assertTrue(tieneError(resultado, "codigo_libro", "Código no encontrado en el catálogo"));
    }

    // --- Regla 2: rut_usuario ---

    @Test
    void rutValidoDebeSerAceptado() {
        ResultadoValidacion resultado = validator.validar("INF-0001,20.345.678-6,estudiante,2026-11-10,2026-11-15");

        assertTrue(resultado.valido());
    }

    @Test
    void rutConFormatoInvalidoDebeFallar() {
        ResultadoValidacion resultado = validator.validar("INF-0001,20345678-6,estudiante,2026-11-10,2026-11-15");

        assertFalse(resultado.valido());
        assertTrue(tieneError(resultado, "rut_usuario", "Formato de RUT no válido"));
    }

    @Test
    void rutConDigitoVerificadorIncorrectoDebeFallar() {
        ResultadoValidacion resultado = validator.validar("INF-0001,20.345.678-9,estudiante,2026-11-10,2026-11-15");

        assertFalse(resultado.valido());
        assertTrue(tieneError(resultado, "rut_usuario", "Dígito verificador incorrecto"));
    }

    // --- Regla 3: tipo_usuario ---

    @Test
    void tipoUsuarioDocenteDebeSerValido() {
        ResultadoValidacion resultado = validator.validar("INF-0042,20.345.678-6,docente,2026-11-10,2026-11-24");

        assertTrue(resultado.valido());
    }

    @Test
    void tipoUsuarioFuncionarioDebeSerValido() {
        ResultadoValidacion resultado = validator.validar("INF-0042,20.345.678-6,funcionario,2026-11-10,2026-11-20");

        assertTrue(resultado.valido());
    }

    @Test
    void tipoUsuarioInvalidoDebeFallar() {
        ResultadoValidacion resultado = validator.validar("INF-0042,20.345.678-6,externo,2026-11-10,2026-11-15");

        assertFalse(resultado.valido());
        assertTrue(tieneError(resultado, "tipo_usuario", "Tipo de usuario no válido"));
    }

    // --- Regla 4: fecha_prestamo ---

    @Test
    void fechaPrestamoInexistenteDebeFallar() {
        ResultadoValidacion resultado = validator.validar("INF-0042,20.345.678-6,estudiante,2026-02-30,2026-03-02");

        assertFalse(resultado.valido());
        assertTrue(tieneError(resultado, "fecha_prestamo", "Formato de fecha no válido"));
    }

    @Test
    void fechaPrestamoPosteriorAHoyDebeFallar() {
        String manana = LocalDate.now().plusDays(1).toString();
        String devolucion = LocalDate.now().plusDays(3).toString();
        String cadena = String.format("INF-0042,20.345.678-6,estudiante,%s,%s", manana, devolucion);

        ResultadoValidacion resultado = validator.validar(cadena);

        assertFalse(resultado.valido());
        assertTrue(tieneError(resultado, "fecha_prestamo", "La fecha de préstamo no puede ser posterior a la fecha actual"));
    }

    // --- Regla 5: fecha_devolucion ---

    @Test
    void fechaDevolucionConFormatoInvalidoDebeFallar() {
        ResultadoValidacion resultado = validator.validar("INF-0042,20.345.678-6,estudiante,2026-11-10,17-11-2026");

        assertFalse(resultado.valido());
        assertTrue(tieneError(resultado, "fecha_devolucion", "Formato de fecha no válido"));
    }

    @Test
    void fechaDevolucionIgualOAnteriorAlPrestamoDebeFallar() {
        ResultadoValidacion resultado = validator.validar("INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-10");

        assertFalse(resultado.valido());
        assertTrue(tieneError(resultado, "fecha_devolucion", "La fecha de devolución debe ser posterior a la fecha de préstamo"));
    }

    @Test
    void fechaDevolucionQueExcedePlazoEstudianteDebeFallar() {
        ResultadoValidacion resultado = validator.validar("INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-18");

        assertFalse(resultado.valido());
        assertTrue(tieneError(resultado, "fecha_devolucion", "El plazo excede el máximo permitido para el tipo de usuario"));
    }

    @Test
    void siTipoUsuarioEsInvalidoNoDebeReportarErrorDerivadoEnFechaDevolucion() {
        // Aunque pasan 20 días, tipo_usuario es inválido, así que solo se valida el formato de fecha_devolucion
        ResultadoValidacion resultado = validator.validar("INF-0042,20.345.678-6,invitado,2026-11-10,2026-11-30");

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertTrue(tieneError(resultado, "tipo_usuario", "Tipo de usuario no válido"));
    }

    private boolean tieneError(ResultadoValidacion resultado, String campo, String mensaje) {
        return resultado.errores().stream()
                .anyMatch(e -> e.campo().equals(campo) && e.mensaje().equals(mensaje));
    }
}