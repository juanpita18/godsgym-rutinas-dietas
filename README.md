# God’s Gym — Gestión de rutinas y dietas

Aplicación web para apoyar la gestión de un gimnasio, con módulos para usuarios, entrenadores, clientes, rutinas, planes de alimentación y seguimiento del progreso físico.

## Tecnologías

- Java 21
- Spring Boot 3.5.3
- Spring MVC y Thymeleaf
- Spring Data JPA / Hibernate
- Spring Security
- MySQL
- Bootstrap 5.3.3, HTML, CSS y JavaScript
- Maven
- JUnit 5 y H2 para pruebas

## Funcionalidades incluidas

- Autenticación y autorización basada en roles.
- Roles de administrador, entrenador y cliente.
- Gestión de clientes y entrenadores.
- Gestión y asignación de rutinas.
- Gestión de dietas, alimentos y comidas.
- Registro y consulta del progreso físico.
- Vistas web renderizadas con Thymeleaf.
- Pruebas automatizadas con base de datos H2.

## Requisitos

- JDK 21
- MySQL 8 o compatible
- Maven (opcional: el proyecto incluye Maven Wrapper)

## Configuración local

1. Clona el repositorio:

   ```bash
   git clone URL_DEL_REPOSITORIO
   cd rutinas-dietas
   ```

2. Crea una base de datos en MySQL:

   ```sql
   CREATE DATABASE godsgym_db;
   ```

3. Configura las variables de entorno usadas por el perfil `dev`:

   - `DB_USER`: usuario de MySQL (por defecto `root`).
   - `DB_PASS`: contraseña de MySQL (por defecto vacía).

   No guardes contraseñas reales en el repositorio.

4. Ejecuta la aplicación con Maven Wrapper:

   En Windows:

   ```powershell
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
   ```

   En Linux/macOS:

   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
   ```

5. Abre `http://localhost:8080`.

## Ejecutar pruebas

Windows:

```powershell
.\mvnw.cmd test
```

Linux/macOS:

```bash
./mvnw test
```

## Configuración de producción

El perfil `prod` espera las variables `DB_URL`, `DB_USER` y `DB_PASS`. Configúralas en el entorno de despliegue. No publiques credenciales ni datos reales de clientes.

## Notas de seguridad

- Las contraseñas de usuarios se codifican con BCrypt.
- Spring Security y la protección CSRF están configuradas.
- Los seeders de demostración contienen credenciales de ejemplo y no deben habilitarse en un entorno público sin reemplazarlas por credenciales seguras.
- Antes de desplegar, revisa la política de creación de usuarios, la configuración de base de datos y los datos de prueba.

## Estado

Proyecto de portafolio académico / demostrativo. Las funcionalidades y pruebas deben validarse en el entorno donde se vaya a ejecutar.
