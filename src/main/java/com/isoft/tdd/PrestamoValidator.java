package com.isoft.tdd;

import java.util.List;

public class PrestamoValidator {

    public ResultadoValidacion validar(String cadena) {
        return new ResultadoValidacion(false, List.of());
    }
}