# RMSTORE — microservicio de Catálogos

Responsable del equipo: Julián Romero. Conserva la arquitectura y los endpoints
de su proyecto, con ajustes de ejecución y pruebas para esta revisión.
Utiliza Java 17 o superior, Spring Boot 4.1.2, JPA y MySQL.

## Ejecutar

Con MySQL configurado, desde esta carpeta:

```bash
./mvnw -B -ntp spring-boot:run
```

API predeterminada: `http://127.0.0.1:8082/api/v1/categorias`.
Swagger: `http://127.0.0.1:8082/swagger-ui/index.html`.
Base `rmstore_catalogo_db` en `127.0.0.1:3317`, usuario `rmstore_app`.
El proyecto completo configura esa base y los permisos mediante Compose.
Puede utilizarse CATALOGOS_DB_URL, DB_USER, DB_PASSWORD, DB_PORT y CATALOGOS_PORT.
Si existe la variable estándar SERVER_PORT, Spring Boot le da prioridad.

Hibernate conserva `ddl-auto=update`; `import.sql` se ejecuta explícitamente
después de crear las tablas. Los INSERT comprueban existencia por nombre para
evitar duplicados. No se borran ni se reemplazan los registros existentes.

Se conservaron GET `/api/v1/categorias`, GET `/buscar?id=...`, POST `/add` y
DELETE `/{id}`, y sus equivalentes históricos de productos. React consulta las
categorías de este servicio; el inventario comercial utiliza el otro microservicio.
No existe sincronización entre los productos históricos de Catálogos y Productos.

## Pruebas

```bash
./mvnw -B -ntp clean verify
```

8 pruebas aprobadas. El contexto usa H2 solo en testing para no requerir la base
MySQL de un desarrollador. El control JaCoCo exige 60 % por clase en instrucciones,
ramas, métodos y líneas. Los DTO y accesores generados que JaCoCo filtra no son
evidencia de comportamiento probado. Los reportes se generan en
`target/site/jacoco/index.html` y se incluyen en `evidencias/` para la revisión.

La configuración existente permite acceso a `/api/v1/**`; todavía no implementa
autorización JWT. Se retiró la declaración duplicada de springdoc 2.5.0 y se
conservó 3.2.0 con Spring Boot 4.1.2. También se hizo ejecutable Maven Wrapper.
