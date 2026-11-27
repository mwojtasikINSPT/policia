
# 🚔 Sistema de Gestión Policial

Aplicación web **full stack** de gestión policial desarrollada en **Java 21**, con **Spring Boot** en el backend, **Vaadin** en el frontend y **MySQL** como base de datos.

Permite administrar entidades bancarias, sucursales, usuarios, asaltantes, bandas, asaltos, casos judiciales, sentencias, contratos de vigilancia y defensa judicial mediante una interfaz web conectada a una API REST.

El sistema está diseñado siguiendo los principios de **Programación Orientada a Objetos (POO)**, **SOLID**, separación de responsabilidades y arquitectura por capas.

## 📌 Funcionalidades

- 🏦 Gestión de entidades bancarias y sucursales.
- 👮 Gestión de usuarios, roles y permisos configurables.
- 🔍 Gestión de asaltantes, bandas y asaltos.
- ⚖️ Gestión de jueces, casos judiciales y sentencias individuales.
- 🛡️ Gestión de contratos de vigilancia.
- 👨‍⚖️ Asignación, reasignación y desvinculación de abogados defensores.
- 📂 Consulta de defendidos y sus casos judiciales.
- 📄 Presentación y consulta de pruebas de defensa.
- 📎 Incorporación y descarga de archivos adjuntos.
- 🔑 Autenticación y autorización mediante permisos por entidad.
- ⚙️ Habilitaciones profesionales configurables por rol.
- ♻️ Baja lógica, reactivación y conservación del historial según las reglas de negocio.
- 🔢 Generación automática de códigos identificatorios.
- 🔎 Filtros dinámicos y consultas de entidades relacionadas.
- ⚠️ Validaciones y manejo global de excepciones.
- 📝 Auditoría de creación y modificación.
- 🧪 Pruebas automatizadas unitarias y de integración.

## 🛠️ Tecnologías

- Java 21
- Spring Boot 4.1.1
- Vaadin 25.3.0
- Spring Data JPA
- Hibernate
- Spring Security
- MySQL
- Apache PDFBox
- Docker y Docker Compose
- Git y GitHub
- Maven
- Lombok
- JUnit y Mockito
- H2 para pruebas automatizadas

## 📁 Estructura del proyecto

El repositorio contiene dos aplicaciones independientes:

- **`policia-backend/`**: API REST desarrollada con Spring Boot.
- **`policia-frontend/`**: aplicación web desarrollada con Spring Boot y Vaadin.

Ambas aplicaciones cuentan con configuración para ejecutarse en contenedores Docker.

### Arquitectura del backend

El backend está organizado por capas:

| Componente | Responsabilidad |
| --- | --- |
| Controllers | Recepción de solicitudes HTTP y delegación de operaciones. |
| DTOs | Transferencia y validación de datos. |
| Services | Lógica de negocio y coordinación de operaciones. |
| Repositories | Acceso y persistencia de datos. |
| Models | Representación del dominio y encapsulamiento de reglas propias de las entidades. |
| Security | Autenticación, autorización y control de acceso. |
| Configs | Configuración de la aplicación. |
| Validations | Validaciones específicas. |
| Exceptions | Excepciones y tratamiento centralizado de errores. |
| Utils | Funcionalidades auxiliares reutilizables. |

### Arquitectura del frontend

El frontend consume la API REST mediante clientes HTTP y utiliza componentes Vaadin para construir las interfaces de usuario.

Sus responsabilidades incluyen:

- Presentación de información.
- Gestión de formularios y diálogos.
- Validaciones de entrada.
- Filtros dinámicos y paginación.
- Gestión de la sesión del usuario.
- Visualización de funcionalidades según los permisos disponibles.
- Comunicación con el backend mediante DTOs y clientes HTTP.

Las restricciones visuales complementan la seguridad, pero no reemplazan las validaciones y autorizaciones del backend.

## 🧩 Diseño orientado a objetos y SOLID

El diseño del sistema aplica los siguientes criterios:

- Encapsulamiento de atributos y reglas de negocio.
- Separación de responsabilidades entre capas.
- Delegación de operaciones.
- Composición de objetos.
- Uso de interfaces y polimorfismo cuando existe una necesidad concreta.
- Inyección de dependencias.
- Reutilización de componentes.
- Protección de colecciones y estados internos.
- Validación de invariantes antes de modificar entidades.

Se aplican los cinco principios SOLID:

- **SRP:** separación de responsabilidades entre controladores, servicios, repositorios y entidades.
- **OCP:** extensión de comportamientos mediante componentes especializados, como las reglas de baja de usuarios.
- **LSP:** implementaciones compatibles con los contratos definidos por sus interfaces.
- **ISP:** interfaces orientadas a responsabilidades específicas.
- **DIP:** utilización de abstracciones e inyección de dependencias.

Se prioriza un diseño sencillo, mantenible y extensible, evitando abstracciones innecesarias.

El código productivo del backend utiliza programación orientada a objetos tradicional. En los componentes Vaadin y las pruebas automatizadas se permite programación funcional cuando resulta apropiada.

## 🔐 Seguridad

La API utiliza **Spring Security** con autenticación **HTTP Basic** y contraseñas almacenadas mediante **BCrypt**.

### Autenticación

Los usuarios se identifican mediante su código único y contraseña.

Para acceder al sistema, tanto el usuario como su rol deben encontrarse activos.

El backend utiliza una política de sesiones sin estado (stateless), verificando la autenticación en cada solicitud.

### Roles y permisos

Los roles son configurables y contienen permisos asociados a las entidades del sistema.

Los tipos de permisos disponibles son:

| Permiso | Descripción |
| --- | --- |
| `LECTURA` | Consulta general de registros autorizados. |
| `ESCRITURA` | Operaciones de modificación autorizadas. |
| `LECTURA_DATOS_PROPIOS` | Consulta restringida a registros vinculados al usuario autenticado. |
| `CAMBIAR_CONTRASENA_PROPIA` | Modificación de la contraseña del propio usuario. |

Las autorizaciones se determinan mediante permisos, no mediante nombres, códigos o identificadores de roles.

Dos roles con los mismos permisos poseen las mismas autorizaciones, sin perjuicio de las restricciones de negocio y de acceso a registros particulares.

El backend verifica los permisos de operación y el alcance de los datos accesibles.

### Habilitaciones profesionales

Los roles cuentan con habilitaciones independientes de los permisos:

- `habilitadoParaDefensa`
- `habilitadoParaVigilancia`

Estas habilitaciones determinan si los usuarios pueden ejercer determinadas responsabilidades dentro del sistema.

Las habilitaciones profesionales no reemplazan los permisos de acceso.

No se permite retirar una habilitación cuando existen relaciones o compromisos vigentes que requieren dicha capacidad.

### Control de acceso

El sistema incorpora:

- Verificación de usuarios y roles activos.
- Autorización por entidad y operación.
- Restricción de acceso a registros propios.
- Validación de relaciones entre usuarios y registros.
- Protección de endpoints.
- Autorización a nivel de método.
- Configuración de CORS.
- Manejo centralizado de accesos denegados.
- Gestión y cierre de sesiones en el frontend.

Para despliegues públicos se requiere utilizar HTTPS y configurar adecuadamente las credenciales y variables de entorno.

## 👨‍⚖️ Defensa judicial

El sistema permite gestionar la representación legal de los asaltantes involucrados en casos judiciales.

### Asignación de abogados defensores

- Un asaltante puede tener un único abogado defensor asignado.
- Un abogado defensor puede representar a varios asaltantes.
- La asignación requiere el permiso de escritura sobre la entidad Asaltante.
- El defensor debe ser un usuario activo, con rol activo y habilitación para ejercer la defensa.
- Se permite asignar, reasignar y desvincular defensores.
- La baja de un usuario desvincula sus defendidos cuando corresponde.
- La reactivación no recupera automáticamente las asignaciones anteriores.

### Consulta de defendidos

Los usuarios autorizados para ejercer la defensa pueden consultar, según sus permisos y relaciones vigentes:

- Datos de sus defendidos.
- Casos judiciales en los que participan.
- Información judicial correspondiente a cada defendido.
- Sentencias individuales.
- Pruebas de defensa presentadas.

El acceso restringido a datos propios no permite consultar información privada de otros asaltantes.

### Presentación de pruebas

Las pruebas de defensa incluyen:

- Descripción obligatoria.
- Fecha de presentación registrada por el servidor.
- Usuario autor de la presentación.
- Asaltante defendido.
- Caso judicial correspondiente.
- Archivo adjunto opcional.

La presentación requiere los permisos correspondientes, una asignación de defensa vigente y un caso judicial abierto.

Las pruebas presentadas conservan su autoría y no pueden modificarse ni eliminarse mediante las operaciones disponibles del sistema.

En caso de reasignación, el nuevo defensor puede consultar las pruebas anteriores de su defendido según sus permisos. El defensor anterior pierde el acceso derivado de la asignación.

### Archivos adjuntos

Se admite un archivo opcional por prueba, con un tamaño máximo de **2 MiB**.

Formatos admitidos:

- PDF
- JPG / JPEG
- PNG
- TXT

El backend valida el tamaño, formato y contenido del archivo.

Los archivos se almacenan en MySQL y su descarga está protegida mediante las correspondientes reglas de autorización.

## ⚖️ Casos judiciales y sentencias

El sistema permite registrar casos judiciales asociados a asaltos y gestionar individualmente la situación judicial de cada asaltante involucrado.

Cada sentencia contempla:

- Estado de la sentencia.
- Condición de condenado o no condenado.
- Tiempo de condena cuando corresponde.

Las reglas de negocio garantizan la coherencia entre la condición de condenado y el tiempo de condena.

El estado de una sentencia se administra mediante operaciones específicas del dominio, evitando modificaciones arbitrarias.

## ♻️ Estados, códigos y auditoría

Las entidades aplicables permiten baja lógica mediante el atributo `activo`.

El sistema contempla:

- Validación de motivos de baja.
- Reactivación cuando las reglas de negocio lo permiten.
- Conservación del historial.
- Control de relaciones y compromisos vigentes.
- Restricción de la baja del propio usuario.
- Desvinculación de defendidos cuando corresponde.
- Restricción de baja de usuarios con contratos de vigilancia pendientes.

Las reglas de baja se aplican según las relaciones y responsabilidades reales del usuario, independientemente del nombre de su rol.

Los códigos públicos se generan automáticamente mediante prefijos y numeración, por ejemplo:

- `SUC00001`
- `VIG00001`
- `ABO00001`

El sistema registra fechas y usuarios de creación y modificación mediante mecanismos de auditoría.

## 🔎 Consultas y filtros

La API permite consultar, entre otras relaciones:

- Contratos de vigilancia por vigilante o sucursal.
- Asaltos por sucursal o asaltante.
- Sucursales por entidad bancaria.
- Casos judiciales por asaltante o juez.
- Defendidos por abogado defensor.
- Pruebas de defensa por asaltante y caso judicial.

Los filtros funcionales de búsqueda se realizan en el frontend sobre los registros autorizados.

Las restricciones de seguridad y acceso a datos propios se aplican en el backend, evitando enviar información que el usuario no está autorizado a consultar.

## 🚀 Instalación y ejecución local

### Requisitos

- JDK 21.
- Maven o Maven Wrapper.
- MySQL Server.
- Git.

### Clonar el repositorio

```bash
git clone https://github.com/mwojtasikINSPT/policia.git
cd policia
```

### Backend

1. Abrir la carpeta `policia-backend/` como proyecto Maven.

2. En `policia-backend/src/main/resources/`, copiar el archivo `application-local-EXAMPLE.properties` y renombrar la copia como `application-local.properties`.

3. Configurar los datos de conexión a MySQL:

   ```properties
   DB_URL=jdbc:mysql://localhost:3306/policia_db?createDatabaseIfNotExist=true
   DB_USERNAME=root
   DB_PASSWORD=TU_PASSWORD
   ```

4. Iniciar la aplicación desde el IDE o ejecutar, dentro de `policia-backend/`:

   ```bash
   mvn spring-boot:run
   ```

La API estará disponible en:

```text
http://localhost:8080/api
```

### Frontend

1. Abrir la carpeta `policia-frontend/` como proyecto Maven.

2. Verificar la dirección de conexión al backend.

   La variable de entorno `BACKEND_URL` permite configurar la dirección de la API.

   Para ejecución local:

   ```text
   http://localhost:8080/api
   ```

3. Iniciar la aplicación desde el IDE o ejecutar, dentro de `policia-frontend/`:

   ```bash
   mvn spring-boot:run
   ```

4. Acceder desde el navegador:

   ```text
   http://localhost:8081
   ```

## 🗄️ Base de datos

El proyecto utiliza **MySQL** como sistema de persistencia.

Para el desarrollo local se utiliza una base de datos denominada `policia_db`.

### Inicialización automática

- La base de datos local puede crearse automáticamente mediante la configuración de conexión.
- Hibernate genera o actualiza las tablas necesarias.
- `InicializadorDatos` carga los datos iniciales cuando la inicialización está habilitada y se cumplen las condiciones correspondientes.
- Los datos iniciales incluyen información para realizar pruebas de uso del sistema.

**No es necesario ejecutar manualmente `data.sql`.**

Los archivos de configuración local que contienen credenciales están excluidos del seguimiento de Git.

## 🧪 Pruebas automatizadas

El proyecto cuenta con pruebas automatizadas de:

- Entidades y reglas de negocio.
- Servicios.
- Repositorios.
- Controladores.
- Autenticación y autorización.
- Integración.
- Inicialización de la aplicación.

### Ejecutar las pruebas

Desde la carpeta `policia-backend/`:

```bash
mvn test
```

Desde la carpeta `policia-frontend/`:

```bash
mvn test
```

Las pruebas del backend utilizan **H2** de forma independiente de la base MySQL local.

La carga de datos iniciales está deshabilitada en la configuración de pruebas del backend.

### Últimos resultados registrados

| Componente | Pruebas aprobadas |
| --- | ---: |
| Backend | 601 |
| Frontend | 1 |
| **Total** | **602** |

Las pruebas finalizaron sin errores ni fallos.

## 🐳 Contenedores Docker

El proyecto está preparado para ejecutarse mediante contenedores Docker.

El backend y MySQL pueden iniciarse con Docker Compose, mientras que el frontend dispone de su propio Dockerfile.

### Iniciar el backend y MySQL

1. Instalar e iniciar Docker Desktop.
2. Clonar el repositorio.
3. Dentro de `policia-backend/`, copiar `.env.example` y renombrar la copia como `.env`.
4. Configurar la contraseña de MySQL:

   ```env
   DB_PASSWORD=TU_PASSWORD
   ```

5. Desde la carpeta `policia-backend/`, ejecutar:

   ```bash
   docker compose up --build -d
   ```

La API estará disponible en:

```text
http://localhost:8080/api
```

Docker configura la base de datos. Hibernate genera las tablas e `InicializadorDatos` carga los datos iniciales cuando corresponde.

Los datos de MySQL se conservan mediante un volumen de Docker.

### Comandos útiles

Consultar el estado de los contenedores:

```bash
docker compose ps
```

Consultar los logs del backend:

```bash
docker compose logs backend --tail=50
```

Detener los contenedores:

```bash
docker compose down
```

### Frontend Vaadin

El frontend puede construirse y ejecutarse mediante su Dockerfile, publicando el puerto `8081` y configurando `BACKEND_URL` según la ubicación del backend.

El archivo `.env` está excluido de Git para proteger las credenciales. Se proporciona `.env.example` como referencia.

Docker es opcional para el desarrollo local. El proyecto también puede ejecutarse desde NetBeans, Visual Studio Code u otro IDE compatible con Java y Maven.

## ☁️ Despliegue en la nube

El proyecto está preparado para desplegar sus componentes de manera independiente:

| Componente | Tecnología |
| --- | --- |
| Frontend | Spring Boot y Vaadin |
| Backend | Spring Boot y API REST |
| Base de datos | MySQL |

Frontend: [enlace público de Railway.](https://sistema-policia.up.railway.app)
Backend: API REST desplegada en Railway.
Base de datos: MySQL en Railway.

El sistema se encuentra desplegado en Railway con fines académicos. Su disponibilidad está sujeta a la vigencia del plan de prueba de la plataforma.

## 📚 Autoría y referencias

Este proyecto fue desarrollado como trabajo académico para la cátedra de **Programación II** del profesor Miguel Silva, correspondiente a la **Tecnicatura en Informática Aplicada del INSPT UTN**.

El diseño, la implementación, las decisiones técnicas y las pruebas fueron realizados por sus autoras, utilizando como referencia el material bibliográfico proporcionado por la cátedra.

Durante el desarrollo se utilizaron herramientas de **inteligencia artificial como apoyo** para consultas técnicas, resolución de errores y revisión de código.

La responsabilidad sobre el funcionamiento y el contenido del proyecto corresponde a sus autoras.
