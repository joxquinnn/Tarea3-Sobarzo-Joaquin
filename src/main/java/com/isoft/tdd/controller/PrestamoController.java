package com.isoft.tdd.controller;

import com.isoft.tdd.ErrorValidacion;
import com.isoft.tdd.PrestamoValidator;
import com.isoft.tdd.ResultadoValidacion;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/prestamos")
public class PrestamoController {

    private static final String MENSAJE_EXITO = "Préstamo validado correctamente";
    private static final String CAMPO_CADENA = "cadena";

    private final PrestamoValidator validator = new PrestamoValidator();

    public record SolicitudPrestamo(String cadena) {
    }

    public sealed interface RespuestaApi permits RespuestaExitosa, RespuestaError {
    }

    public record RespuestaExitosa(boolean valido, String mensaje, String timestamp)
            implements RespuestaApi {
    }

    public record RespuestaError(boolean valido, List<ErrorValidacion> errores, String timestamp)
            implements RespuestaApi {
    }

    @PostMapping("/validar")
    public ResponseEntity<RespuestaApi> validar(
            @RequestBody(required = false) SolicitudPrestamo solicitud) {
        String cadena = (solicitud == null) ? null : solicitud.cadena();
        ResultadoValidacion resultado = validator.validar(cadena);
        String timestamp = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();

        if (resultado.valido()) {
            return ResponseEntity.ok(new RespuestaExitosa(true, MENSAJE_EXITO, timestamp));
        }

        RespuestaError cuerpoError = new RespuestaError(false, resultado.errores(), timestamp);
        if (esErrorDeEstructura(resultado.errores())) {
            return ResponseEntity.badRequest().body(cuerpoError);
        }
        return ResponseEntity.ok(cuerpoError);
    }

    private boolean esErrorDeEstructura(List<ErrorValidacion> errores) {
        return errores.size() == 1 && CAMPO_CADENA.equals(errores.getFirst().campo());
    }
}