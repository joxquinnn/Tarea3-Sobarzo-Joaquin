package com.isoft.tdd;

import java.util.List;

public record ResultadoValidacion(boolean valido, List<ErrorValidacion> errores) {
}