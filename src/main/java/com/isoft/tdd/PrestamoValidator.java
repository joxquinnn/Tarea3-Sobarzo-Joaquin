package com.isoft.tdd;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public class PrestamoValidator {

    private static final int TOTAL_CAMPOS = 5;
    private static final String ARCHIVO_CATALOGO = "libros.csv";

    private static final String CAMPO_CADENA = "cadena";
    private static final String CAMPO_CODIGO_LIBRO = "codigo_libro";
    private static final String CAMPO_RUT_USUARIO = "rut_usuario";
    private static final String CAMPO_TIPO_USUARIO = "tipo_usuario";
    private static final String CAMPO_FECHA_PRESTAMO = "fecha_prestamo";
    private static final String CAMPO_FECHA_DEVOLUCION = "fecha_devolucion";

    private static final String MSG_CANTIDAD_CAMPOS = "La cadena debe contener exactamente 5 campos";
    private static final String MSG_CODIGO_FORMATO = "Formato de código no válido";
    private static final String MSG_CODIGO_NO_ENCONTRADO = "Código no encontrado en el catálogo";
    private static final String MSG_RUT_FORMATO = "Formato de RUT no válido";
    private static final String MSG_RUT_DV = "Dígito verificador incorrecto";
    private static final String MSG_TIPO_INVALIDO = "Tipo de usuario no válido";
    private static final String MSG_FECHA_FORMATO = "Formato de fecha no válido";
    private static final String MSG_FECHA_PRESTAMO_FUTURA = "La fecha de préstamo no puede ser posterior a la fecha actual";
    private static final String MSG_FECHA_DEVOLUCION_ANTERIOR = "La fecha de devolución debe ser posterior a la fecha de préstamo";
    private static final String MSG_PLAZO_EXCEDIDO = "El plazo excede el máximo permitido para el tipo de usuario";

    private static final Pattern CODIGO_PATTERN = Pattern.compile("^[A-Z]{3}-\\d{4}$");
    private static final Pattern RUT_PATTERN = Pattern.compile("^\\d{2}\\.\\d{3}\\.\\d{3}-[0-9K]$");
    private static final DateTimeFormatter FECHA_FORMATTER = DateTimeFormatter
            .ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final Map<String, Long> PLAZOS_MAXIMOS = Map.of(
            "estudiante", 7L,
            "funcionario", 10L,
            "docente", 14L);

    private final Set<String> catalogo;

    public PrestamoValidator() {
        this.catalogo = cargarCatalogo();
    }

    public ResultadoValidacion validar(String cadena) {
        List<ErrorValidacion> errores = new ArrayList<>();

        if (cadena == null) {
            errores.add(new ErrorValidacion(CAMPO_CADENA, MSG_CANTIDAD_CAMPOS));
            return new ResultadoValidacion(false, errores);
        }

        String[] campos = cadena.split(",", -1);
        if (campos.length != TOTAL_CAMPOS) {
            errores.add(new ErrorValidacion(CAMPO_CADENA, MSG_CANTIDAD_CAMPOS));
            return new ResultadoValidacion(false, errores);
        }

        String codigoLibro = campos[0];
        String rutUsuario = campos[1];
        String tipoUsuario = campos[2];
        String fechaPrestamoStr = campos[3];
        String fechaDevolucionStr = campos[4];

        validarCodigoLibro(codigoLibro, errores);
        validarRut(rutUsuario, errores);
        boolean tipoValido = validarTipoUsuario(tipoUsuario, errores);
        LocalDate fechaPrestamo = validarFechaPrestamo(fechaPrestamoStr, errores);
        validarFechaDevolucion(fechaDevolucionStr, fechaPrestamo, tipoUsuario, tipoValido, errores);

        return new ResultadoValidacion(errores.isEmpty(), errores);
    }

    private void validarCodigoLibro(String codigoLibro, List<ErrorValidacion> errores) {
        if (!CODIGO_PATTERN.matcher(codigoLibro).matches()) {
            errores.add(new ErrorValidacion(CAMPO_CODIGO_LIBRO, MSG_CODIGO_FORMATO));
        } else if (!catalogo.contains(codigoLibro)) {
            errores.add(new ErrorValidacion(CAMPO_CODIGO_LIBRO, MSG_CODIGO_NO_ENCONTRADO));
        }
    }

    private void validarRut(String rutUsuario, List<ErrorValidacion> errores) {
        if (!RUT_PATTERN.matcher(rutUsuario).matches()) {
            errores.add(new ErrorValidacion(CAMPO_RUT_USUARIO, MSG_RUT_FORMATO));
        } else if (!digitoVerificadorValido(rutUsuario)) {
            errores.add(new ErrorValidacion(CAMPO_RUT_USUARIO, MSG_RUT_DV));
        }
    }

    private boolean validarTipoUsuario(String tipoUsuario, List<ErrorValidacion> errores) {
        boolean valido = PLAZOS_MAXIMOS.containsKey(tipoUsuario);
        if (!valido) {
            errores.add(new ErrorValidacion(CAMPO_TIPO_USUARIO, MSG_TIPO_INVALIDO));
        }
        return valido;
    }

    private LocalDate validarFechaPrestamo(String fechaPrestamoStr, List<ErrorValidacion> errores) {
        LocalDate fechaPrestamo = parsearFecha(fechaPrestamoStr);
        if (fechaPrestamo == null) {
            errores.add(new ErrorValidacion(CAMPO_FECHA_PRESTAMO, MSG_FECHA_FORMATO));
            return null;
        }
        if (fechaPrestamo.isAfter(LocalDate.now())) {
            errores.add(new ErrorValidacion(CAMPO_FECHA_PRESTAMO, MSG_FECHA_PRESTAMO_FUTURA));
            return null;
        }
        return fechaPrestamo;
    }

    private void validarFechaDevolucion(
            String fechaDevolucionStr,
            LocalDate fechaPrestamo,
            String tipoUsuario,
            boolean tipoValido,
            List<ErrorValidacion> errores) {
        LocalDate fechaDevolucion = parsearFecha(fechaDevolucionStr);
        if (fechaDevolucion == null) {
            errores.add(new ErrorValidacion(CAMPO_FECHA_DEVOLUCION, MSG_FECHA_FORMATO));
            return;
        }

        if (fechaPrestamo == null || !tipoValido) {
            return;
        }

        if (!fechaDevolucion.isAfter(fechaPrestamo)) {
            errores.add(new ErrorValidacion(CAMPO_FECHA_DEVOLUCION, MSG_FECHA_DEVOLUCION_ANTERIOR));
            return;
        }

        long dias = ChronoUnit.DAYS.between(fechaPrestamo, fechaDevolucion);
        long maxDias = PLAZOS_MAXIMOS.get(tipoUsuario);
        if (dias > maxDias) {
            errores.add(new ErrorValidacion(CAMPO_FECHA_DEVOLUCION, MSG_PLAZO_EXCEDIDO));
        }
    }

    private Set<String> cargarCatalogo() {
        Set<String> codigos = new HashSet<>();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(ARCHIVO_CATALOGO)) {
            if (is == null) {
                return codigos;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                boolean primeraLinea = true;
                String linea;
                while ((linea = reader.readLine()) != null) {
                    if (primeraLinea) {
                        primeraLinea = false;
                        continue;
                    }
                    String[] partes = linea.split(",", -1);
                    if (partes.length > 0 && !partes[0].isBlank()) {
                        codigos.add(partes[0].trim());
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer " + ARCHIVO_CATALOGO, e);
        }
        return codigos;
    }

    private boolean digitoVerificadorValido(String rut) {
        String[] partes = rut.split("-");
        String cuerpo = partes[0].replace(".", "");
        char dvIngresado = partes[1].charAt(0);
        return dvIngresado == calcularDigitoVerificador(cuerpo);
    }

    private char calcularDigitoVerificador(String cuerpo) {
        int suma = 0;
        int multiplicador = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplicador;
            multiplicador = (multiplicador == 7) ? 2 : multiplicador + 1;
        }

        int resto = 11 - (suma % 11);
        if (resto == 11) {
            return '0';
        }
        if (resto == 10) {
            return 'K';
        }
        return Character.forDigit(resto, 10);
    }

    private LocalDate parsearFecha(String fechaStr) {
        try {
            return LocalDate.parse(fechaStr, FECHA_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}