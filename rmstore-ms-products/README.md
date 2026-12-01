# RMSTORE — microservicio de Productos

Responsable del equipo: José Marcet. Java 17 o superior, Spring Boot 3.5.7,
MySQL 8.4, JPA y Flyway. Mantiene productos e inventario de la tienda RMSTORE.

## Ejecutar con Docker

En el ZIP completo, desde la raíz RMSTORE-FINAL:

```bash
bash scripts/preparar-autenticacion-local.sh
docker compose -p rmstore-revision up -d --build --wait mysql productos
```

Este módulo incluye Dockerfile y .dockerignore. Para construirlo de forma
independiente desde esta carpeta:

```bash
docker build -t rmstore/productos:local .
```

La imagen ejecuta Java 17, usa un usuario sin privilegios y comprueba por HTTP
`/api/productos` en su puerto interno 8081. Requiere la base MySQL configurada;
Compose la conecta mediante el hostname mysql y el puerto interno 3306.
El build ejecuta las pruebas y exige el mínimo JaCoCo antes de generar la imagen.
La etapa reportes permite exportar Jacoco y Surefire con Docker Buildx.

## Ejecución manual opcional

Con MySQL configurado (el ZIP completo incluye Compose y el script de inicio),
exporta `RMSTORE_JWT_SECRET` con el valor de `openssl rand -base64 32`.
`RMSTORE_ADMIN_EMAIL` y `RMSTORE_ADMIN_PASSWORD` provisionan el administrador inicial.
Desde esta carpeta:

```bash
./mvnw -B -ntp spring-boot:run
```

Valores locales predeterminados: API `http://127.0.0.1:8081/api/productos`,
base `rmstore` en `127.0.0.1:3317`, usuario `rmstore_app`. La contraseña
de demostración y las variables compatibles se encuentran en la configuración
de aplicación y `.env.example` del proyecto completo. Puede utilizarse DB_URL,
DB_USER, DB_PASSWORD, DB_PORT, SERVER_PORT y CORS_ORIGIN para otro entorno.

La base debe existir y el usuario debe tener permisos; Flyway crea tablas,
restricciones e imágenes y carga los seis productos originales una sola vez.

## API

| Método | Ruta | Acceso | Resultado |
| --- | --- | --- | --- |
| POST | /api/auth/login | Público | 200 con JWT o 401 |
| POST | /api/auth/registro | Público | 201 como CLIENTE, 400 o 409 |
| GET | /api/productos | Público | 200 lista |
| GET | /api/productos/{id} | Público | 200 o 404 |
| POST | /api/productos | ADMIN | 201 con Location, 400 o 409 |
| PUT | /api/productos/{id} | ADMIN | 200, 400 o 404 |
| DELETE | /api/productos/{id} | ADMIN | 204 o 404 |
| POST | /api/productos/descontar-stock | CLIENTE, VENDEDOR o ADMIN | 200, 400, 401, 404 o 409 |
| GET, POST | /api/usuarios | ADMIN | Listar y crear cuentas |
| GET, PUT, DELETE | /api/usuarios/{id} | ADMIN | Consultar, editar y eliminar una cuenta |

El descuento recibe `items` con `id` y `cantidad`. Agrupa códigos repetidos,
bloquea las filas y valida todo antes de descontar. La operación requiere JWT.
El checkout de clientes y el POS envían el token de la sesión. Queda pendiente
la idempotencia ante reintentos.

Las rutas ADMIN reciben el JWT emitido por el login en `Authorization: Bearer`.
Una sesión ausente o vencida devuelve `401`. Una cuenta autenticada con otro rol
recibe `403`. Flyway V2 agrega la tabla de usuarios con contraseñas BCrypt.

Swagger UI está en `http://127.0.0.1:8081/swagger-ui/index.html`. El contrato
OpenAPI JSON se sirve en `http://127.0.0.1:8081/v3/api-docs`.

## Pruebas y cobertura

```bash
./mvnw -B -ntp clean verify
```

32 pruebas con JUnit, Mockito y MockMvc. El build exige 60 % por clase en
instrucciones, ramas, métodos y líneas. Abrir `target/site/jacoco/index.html`.

El archivo ZIP no incluye `.env`, dependencias Maven, `target` ni una base real.
Se reconstruye con el Wrapper y una instancia MySQL configurada.
