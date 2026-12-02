# 🚔 Sistema de Gestión Policial

Aplicación web **full stack** para la gestión policial, bancaria y judicial, desarrollada en Java 21 con Spring Boot, Vaadin y MySQL. Implementa una API REST y una interfaz web independiente, aplicando POO, SOLID y arquitectura por capas.

## 📌 Funcionalidades

- 🏦 Gestión de entidades bancarias y sucursales.
- 🔍 Gestión de asaltantes, bandas y asaltos.
- ⚖️ Gestión de jueces, casos judiciales y sentencias individuales.
- 🛡️ Contratos de vigilancia y control de disponibilidad.
- 👨‍⚖️ Asignación de abogados defensores y consulta de defendidos.
- 📎 Presentación de pruebas de defensa con adjuntos PDF, JPG, PNG o TXT de hasta 2 MiB.
- ⚖️ Asignación de fiscales, consulta de casos propios y presentación de pruebas de culpabilidad.
- 👮 Administración de usuarios, roles, permisos y habilitaciones profesionales.
- ♻️ Bajas lógicas, reactivaciones, desvinculaciones, auditoría y conservación de la autoría histórica.
- 🔎 Búsquedas, filtros dinámicos y paginación en el frontend.

## 🛠️ Tecnologías

| Componente | Tecnologías |
| --- | --- |
| Backend | Java 21, Spring Boot 4.1.1, Spring Data JPA, Hibernate, Lombok |
| Frontend | Vaadin 25.3.0, Spring Boot |
| Seguridad | Spring Security, HTTP Basic, BCrypt |
| Persistencia | MySQL |
| Pruebas | JUnit, Mockito, H2 |
| Herramientas | Maven, Git, GitHub, Docker, Apache PDFBox |

## 🧩 Arquitectura y diseño

- **`policia-backend/`**: API REST organizada en Models, Services, Controllers, DTOs, Repositories, Security, Configs, Exceptions, Validations y Utils.
- **`policia-frontend/`**: interfaz Vaadin, clientes HTTP, DTOs y gestión de sesión y permisos.

La arquitectura fue refactorizada para reducir duplicaciones, unificar componentes relacionados y facilitar su mantenimiento, conservando la separación de responsabilidades.

Se aplican POO tradicional, SOLID e inyección por constructor. Entre los patrones utilizados se destacan **Strategy** (reglas de baja y retiro de habilitaciones), **Repository**, **DTO** y **Adapter**.

Las reglas del dominio se encapsulan en los modelos, los servicios coordinan las operaciones y `GlobalExceptionHandler` centraliza el tratamiento de errores.

## 🔐 Seguridad

- Autenticación HTTP Basic con contraseñas protegidas mediante BCrypt.
- Acceso condicionado a usuarios y roles activos.
- Permisos configurables por entidad y operación, independientes del nombre del rol.
- Restricciones de acceso a datos propios verificadas en el backend.
- Una habilitación profesional opcional por rol: Defensa, Fiscalía o Vigilancia.
- Habilitaciones profesionales independientes de los permisos.
- Pruebas judiciales inmutables con conservación de la autoría original.
- Gestión de sesión, cierre por inactividad y configuración de CORS.

Para despliegues públicos se requiere HTTPS y una configuración segura de credenciales.

## 🚀 Instalación y ejecución

**Requisitos:** JDK 21, Maven o Maven Wrapper, MySQL Server y Git.

```bash
git clone https://github.com/mwojtasikINSPT/policia.git
cd policia
```

### Backend

En `policia-backend/src/main/resources/`, copiar `application-local-EXAMPLE.properties` como `application-local.properties` y configurar la conexión:

```properties
DB_URL=jdbc:mysql://localhost:3306/policia_db?createDatabaseIfNotExist=true
DB_USERNAME=root
DB_PASSWORD=TU_PASSWORD
```

Desde `policia-backend/` ejecutar:

```bash
mvn spring-boot:run
```

API REST: `http://localhost:8080/api`

Hibernate administra la estructura de las tablas según la configuración. `InicializadorDatos` carga los datos iniciales cuando no existen roles. Las bases existentes pueden requerir migraciones de esquema y datos.

### Frontend

Desde `policia-frontend/` ejecutar:

```bash
mvn spring-boot:run
```

Aplicación: `http://localhost:8081`

La variable `BACKEND_URL` permite configurar la dirección de la API.

### 🐳 Docker (opcional)

En `policia-backend/`, copiar `.env.example` como `.env`, configurar `DB_PASSWORD` y ejecutar:

```bash
docker compose up --build -d
```

El frontend dispone de su propio Dockerfile. Los archivos locales con credenciales deben mantenerse fuera de Git.

## 🌐 Despliegue

[Aplicación desplegada en Railway](https://sistema-policia.up.railway.app).

## 🧪 Pruebas

Ejecutar desde cada módulo:

```bash
mvn test
```

El backend utiliza JUnit, Mockito y H2 para las pruebas automatizadas. También se realizan comprobaciones funcionales mediante REST y Playwright.

## 📚 Contexto académico

Proyecto originado en **Programación II**, cátedra del profesor Miguel Silva, de la **Tecnicatura en Informática Aplicada — INSPT UTN**.

La versión actual corresponde a una continuación de desarrollo individual del proyecto académico original. Se utilizaron herramientas de inteligencia artificial como apoyo técnico, revisión de código y comprobación funcional.
