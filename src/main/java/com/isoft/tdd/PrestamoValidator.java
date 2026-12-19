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

    private static final Pattern CODIGO_PATTERN = Pattern.compile("^[A-Z]{3}-\\d{4}$");
    private static final Pattern RUT_PATTERN = Pattern.compile("^\\d{2}\\.\\d{3}\\.\\d{3}-[0-9K]$");
    private static final DateTimeFormatter FECHA_FORMATTER = DateTimeFormatter
            .ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final Map<String, Long> PLAZOS_MAXIMOS = Map.of(
            "estudiante", 7L,
            "funcionario", 10L,
            "docente", 14L
    );

    private final Set<String> catalogo;

    public PrestamoValidator() {
        this.catalogo = cargarCatalogo();
    }

    public ResultadoValidacion validar(String cadena) {
        List<ErrorValidacion> errores = new ArrayList<>();

        if (cadena == null) {
            errores.add(new ErrorValidacion("cadena", "La cadena debe contener exactamente 5 campos"));
            return new ResultadoValidacion(false, errores);
        }

        String[] campos = cadena.split(",", -1);
        if (campos.length != 5) {
            errores.add(new ErrorValidacion("cadena", "La cadena debe contener exactamente 5 campos"));
            return new ResultadoValidacion(false, errores);
        }

        String codigoLibro = campos[0];
        String rutUsuario = campos[1];
        String tipoUsuario = campos[2];
        String fechaPrestamoStr = campos[3];
        String fechaDevolucionStr = campos[4];

        // 1. Código de libro
        if (!CODIGO_PATTERN.matcher(codigoLibro).matches()) {
            errores.add(new ErrorValidacion("codigo_libro", "Formato de código no válido"));
        } else if (!catalogo.contains(codigoLibro)) {
            errores.add(new ErrorValidacion("codigo_libro", "Código no encontrado en el catálogo"));
        }

        // 2. RUT del usuario
        if (!RUT_PATTERN.matcher(rutUsuario).matches()) {
            errores.add(new ErrorValidacion("rut_usuario", "Formato de RUT no válido"));
        } else if (!digitoVerificadorValido(rutUsuario)) {
            errores.add(new ErrorValidacion("rut_usuario", "Dígito verificador incorrecto"));
        }

        // 3. Tipo de usuario
        boolean tipoValido = PLAZOS_MAXIMOS.containsKey(tipoUsuario);
        if (!tipoValido) {
            errores.add(new ErrorValidacion("tipo_usuario", "Tipo de usuario no válido"));
        }

        // 4. Fecha de préstamo
        LocalDate fechaPrestamo = parsearFecha(fechaPrestamoStr);
        boolean fechaPrestamoValida = false;
        if (fechaPrestamo == null) {
            errores.add(new ErrorValidacion("fecha_prestamo", "Formato de fecha no válido"));
        } else if (fechaPrestamo.isAfter(LocalDate.now())) {
            errores.add(new ErrorValidacion("fecha_prestamo", "La fecha de préstamo no puede ser posterior a la fecha actual"));
        } else {
            fechaPrestamoValida = true;
        }

        // 5. Fecha de devolución
        LocalDate fechaDevolucion = parsearFecha(fechaDevolucionStr);
        if (fechaDevolucion == null) {
            errores.add(new ErrorValidacion("fecha_devolucion", "Formato de fecha no válido"));
        } else if (fechaPrestamoValida && tipoValido) {
            if (!fechaDevolucion.isAfter(fechaPrestamo)) {
                errores.add(new ErrorValidacion("fecha_devolucion", "La fecha de devolución debe ser posterior a la fecha de préstamo"));
            } else {
                long dias = ChronoUnit.DAYS.between(fechaPrestamo, fechaDevolucion);
                long maxDias = PLAZOS_MAXIMOS.get(tipoUsuario);
                if (dias > maxDias) {
                    errores.add(new ErrorValidacion("fecha_devolucion", "El plazo excede el máximo permitido para el tipo de usuario"));
                }
            }
        }

        return new ResultadoValidacion(errores.isEmpty(), errores);
    }

    private Set<String> cargarCatalogo() {
        Set<String> codigos = new HashSet<>();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("libros.csv")) {
            if (is == null) {
                return codigos;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String linea = reader.readLine(); // omitir encabezado
                while ((linea = reader.readLine()) != null) {
                    String[] partes = linea.split(",", -1);
                    if (partes.length > 0 && !partes[0].isBlank()) {
                        codigos.add(partes[0].trim());
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer libros.csv", e);
        }
        return codigos;
    }

    private boolean digitoVerificadorValido(String rut) {
        String[] partes = rut.split("-");
        String cuerpo = partes[0].replace(".", "");
        char dvIngresado = partes[1].charAt(0);

        int suma = 0;
        int multiplicador = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplicador;
            multiplicador = (multiplicador == 7) ? 2 : multiplicador + 1;
        }

        int resto = 11 - (suma % 11);
        char dvEsperado;
        if (resto == 11) {
            dvEsperado = '0';
        } else if (resto == 10) {
            dvEsperado = 'K';
        } else {
            dvEsperado = Character.forDigit(resto, 10);
        }

        return dvIngresado == dvEsperado;
    }

    private LocalDate parsearFecha(String fechaStr) {
        try {
            return LocalDate.parse(fechaStr, FECHA_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}