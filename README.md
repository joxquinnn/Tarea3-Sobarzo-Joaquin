# Tarea 3 - Ingeniería de Software

* **Estudiante:** Joaquín Sobarzo
* **Usuario de GitHub:** <tu-usuario>

## Ejemplo de uso con `curl`

### Caso válido (HTTP 200)
```bash
curl -X POST http://localhost:8080/api/prestamos/validar \
  -H "Content-Type: application/json" \
  -d '{"cadena":"INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17"}'
```

### Caso inválido con 5 campos (HTTP 200)
```bash
curl -X POST http://localhost:8080/api/prestamos/validar \
  -H "Content-Type: application/json" \
  -d '{"cadena":"ZZZ-9999,20.345.678-9,externo,2026-02-30,17-11-2026"}'
```

### Caso inválido sin 5 campos (HTTP 400)
```bash
curl -X POST http://localhost:8080/api/prestamos/validar \
  -H "Content-Type: application/json" \
  -d '{"cadena":"INF-0042,20.345.678-6,estudiante,2026-11-10"}'
```

## Informe SonarQube

### Métricas antes y después

| Métrica | Antes | Después |
| --- | --- | --- |
| Bugs | 1 | 0 |
| Vulnerabilidades | 0 | 0 |
| Cobertura | 77.5% | 78.1% |
| Code Smells | 0 | 0 |

### Correcciones realizadas en `feature/SonarQube`

| Commit | Problema reportado por SonarQube | Cambio realizado |
| --- | --- | --- |
| b55dcf2 | Bug Major en `PrestamoValidator.java` (L162): `Use or store the value returned from "readLine" instead of throwing it away.` | Se leyó el archivo únicamente dentro del `while` y se omitió la primera línea con una bandera `primeraLinea` |