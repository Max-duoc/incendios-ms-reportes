# ms-reportes

Microservicio de reportes ciudadanos de incendios forestales (puerto 8081, BD `reportes_db`). Es el **productor SQS**: al crear un reporte publica el evento `ReporteCreado` para que `ms-monitoreo` cree el foco.

## Qué hace
- `POST /api/reportes` (CIUDADANO): crea un reporte PENDIENTE; `usuarioId` sale del JWT.
- `GET /api/reportes`, `GET /api/reportes/{id}`: el ciudadano ve solo los suyos (ajeno -> 404); OPERADOR y ADMIN ven todos. El detalle incluye el historial de estados.
- `PUT /api/reportes/{id}` (dueño, solo PENDIENTE): cambia la descripción.
- `PUT /api/reportes/{id}/estado` (OPERADOR): PENDIENTE -> CONFIRMADO | DESCARTADO. Repetir el estado actual devuelve 200 sin historial nuevo; cualquier otro cambio, 409.
- `GET /actuator/health` público, sin detalles.
- Errores en JSON: `{"status":409,"error":"Conflict","mensaje":"..."}`. Cada respuesta lleva la cabecera `X-Instance`.

## Variables de entorno
| Variable | Descripción | Defecto |
|---|---|---|
| `JWT_SECRET` | Secreto HS256 (>= 32 bytes). **Obligatoria**, sin valor por defecto | - |
| `SERVER_PORT` | Puerto | `8081` |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | PostgreSQL | `jdbc:postgresql://localhost:5432/reportes_db`, `postgres`, `postgres` |
| `EUREKA_URL` / `EUREKA_ENABLED` | Registro en Eureka | `http://localhost:8761/eureka/` / `true` |
| `PUBLIC_HOST` | Hostname con que se registra en Eureka | `localhost` |
| `SQS_ENABLED` | Publicar en SQS | `true` |
| `SQS_QUEUE_URL` | URL de la cola | vacío |
| `AWS_REGION` | Región | `us-east-1` |
| `SQS_ENDPOINT` | Solo emulador local (ElasticMQ) | vacío |

Las credenciales AWS se resuelven con `DefaultCredentialsProvider` (rol de instancia, variables estándar de AWS, etc.). No se guardan claves en el repositorio.

## Ejecutar
```bash
export JWT_SECRET="<minimo-32-bytes>"
export EUREKA_ENABLED=false SQS_ENABLED=false   # opcional en local
mvn spring-boot:run
```

## Probar
```bash
mvn verify
```
Los tests usan H2 (modo PostgreSQL) y un publicador simulado; no requieren red, Docker, Eureka ni SQS. Cubren: creación y publicación del evento solo tras el commit (y no en rollback), que un fallo de SQS no pierde el reporte, 401/403, validación 400, visibilidad por dueño y reglas de estado 409.

## Docker
```bash
docker build -t incendios/ms-reportes:local .
docker run --rm -p 8081:8081 -e JWT_SECRET=... -e DB_URL=... -e DB_USER=... -e DB_PASSWORD=... \
  -e EUREKA_ENABLED=false -e SQS_ENABLED=false incendios/ms-reportes:local
```
Imagen multi-stage (Maven -> JRE 21 alpine), usuario no root, `HEALTHCHECK` sobre `/actuator/health`. Los tests se ejecutan en CI, no durante el build de la imagen.

## Pipeline
`.github/workflows/ci-cd.yml` (GitHub Actions):

1. **Build y test:** ejecuta `mvn verify` en cada push a `main` o `develop` y en cada pull request.
2. **Imagen:** solo en `main`, construye la imagen y la publica en Amazon ECR con el SHA del commit y `latest`.
3. **Despliegue:** solo en `main`, `scripts/deploy.sh` actualiza el servicio `incendios_ms-reportes` de Docker Swarm mediante SSM.

Requiere los secretos `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` y `AWS_SESSION_TOKEN`, que se renuevan con cada sesión del Learner Lab. La infraestructura se crea antes, desde el repositorio `incendios-infra`.


## Limitaciones
- **Publicación best-effort**: el evento se envía a SQS justo después del commit (`@TransactionalEventListener(AFTER_COMMIT)`). Si SQS falla, se registra el error en el log y el reporte queda guardado, pero **no se reintenta** ni se republica (no hay patrón outbox). Un reporte puede quedar sin foco en `ms-monitoreo`.
- Si el proceso cae entre el commit y el envío, el evento también se pierde.
- Los tests automáticos usan un publicador simulado. El envío a SQS real se probó aparte, en AWS, con `scripts/e2e.sh` de `incendios-infra`.

## Uso de IA
Código y documentación desarrollados con apoyo de Claude (Anthropic).
