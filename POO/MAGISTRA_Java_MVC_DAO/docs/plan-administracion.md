# Plan de implementación de la administración de MAGISTRA

Con la base de MAGISTRA ya creada, una migración registrará la cuenta inicial **`admin`**, con contraseña temporal **`admin`**. El administrador tendrá su propio menú de gestión y una opción personal para cambiar su contraseña.

Ambos roles usarán el mismo formulario de acceso. El administrador podrá escribir su nombre de usuario y los postulantes seguirán ingresando con su correo. MAGISTRA validará la contraseña y el estado de la cuenta contra la tabla `usuarios`. La conexión JDBC utilizará la cuenta técnica configurada en `ConexionBD`.

## 1. Registrar la cuenta inicial en la base existente

- Crear la migración incremental `sql/04_administracion.sql`. Añadir a `usuarios` el campo `rol` con los valores `POSTULANTE` y `ADMIN`, un `nombre_usuario` opcional y único y el indicador `clave_inicial`. Las cuentas existentes recibirán `POSTULANTE` y `clave_inicial=0`, conservando su correo, contraseña, estado, intentos y progreso. Mantener el correo único y obligatorio para los postulantes. Permitir un correo nulo para un administrador identificado por su nombre de usuario. [Esquema actual](../sql/01_magistra_schema.sql)
- En esa misma migración, insertar una sola cuenta con nombre de usuario `admin`, nombres y apellidos de presentación «Administrador MAGISTRA», rol `ADMIN`, `estado=1` y `clave_inicial=1`. En `password_hash` se guardará el hash PBKDF2 de la contraseña inicial `admin`, generado con `PasswordUtils.hash` y verificable por el login actual. [Implementación del hash](../src/main/java/pe/edu/magistra/util/PasswordUtils.java)
- Comprobar cada cambio de esquema antes de aplicarlo y reservar el identificador `admin`. Si ya identifica a la cuenta administrativa, repetir la migración conservará su ID, contraseña, indicador y estado. Si el identificador ya pertenece a otra cuenta, incluso como valor antiguo en `correo`, la migración informará del conflicto y conservará esa cuenta y sus permisos. El registro público y la edición de perfiles también respetarán esa reserva.
- Incluir la misma estructura y la cuenta inicial en los scripts de instalación nueva. Documentar en el README cómo actualizar una base con datos y cómo realizar el primer acceso. [Instalador completo](../sql/00_instalacion_completa.sql) · [Esquema por etapas](../sql/01_magistra_schema.sql) · [Script de la raíz](../MAGISTRA_BD.sql)

El alta se hará al aplicar la migración. En cada arranque, `Main` abrirá el formulario de acceso. Al introducir las credenciales, `AuthController` verificará la cuenta registrada en MariaDB. [Inicio de MAGISTRA](../src/main/java/pe/edu/magistra/app/Main.java)

## 2. Adaptar el login, los menús y el cambio de contraseña

- Hoy `UsuarioDAO`, `AuthController.login` y `Session` trabajan exclusivamente con `Postulante`. Usar la clase base `Usuario` en esos contratos, añadir `RolUsuario` y una subclase `Administrador`. El DAO construirá el tipo que corresponda al rol leído. El registro público seguirá creando postulantes. [Contrato del DAO](../src/main/java/pe/edu/magistra/dao/UsuarioDAO.java) · [Autenticación](../src/main/java/pe/edu/magistra/controller/AuthController.java) · [Sesión](../src/main/java/pe/edu/magistra/util/Session.java)
- Cambiar la etiqueta del login a **Usuario o correo**. `buscarActivoPorIdentificador` buscará por nombre de usuario o correo y exigirá `estado=1`. Leer el rol de la fila autenticada. Para las altas y ediciones, `existeCorreo` consultará ambos estados y detectará también los correos de cuentas desactivadas. Normalizar los identificadores de igual forma en el login, el registro y la edición. [Consultas actuales de usuarios](../src/main/java/pe/edu/magistra/dao/impl/UsuarioDAOImpl.java)
- Tras validar la contraseña, abrir `PanelAdminView` para el administrador y `DashboardView` para el postulante. Preparar una comprobación común, `exigirAdministradorActivo`, que los controladores de administración llamarán para consultar o modificar datos. Verificará la identidad de la sesión y el rol y estado vigentes en la base. [Navegación actual tras el login](../src/main/java/pe/edu/magistra/view/LoginView.java)

### Opciones del menú por rol

| Rol | Opciones visibles |
| --- | --- |
| Administrador | Inicio de administración · Usuarios · Banco de preguntas (categorías, temas, preguntas y alternativas) · Gestión de recursos · **Mi cuenta → Cambiar mi contraseña** · Cerrar sesión |
| Postulante | Inicio · Categorías de práctica activas, como Ascenso y Nombramiento · Historial · Progreso · Recursos de consulta · Cerrar sesión |

Cada panel construirá su propio menú. **Gestión de recursos** abrirá el CRUD y **Recursos** abrirá la consulta de materiales del postulante. Al cerrar sesión se descartará el panel anterior y el siguiente ingreso cargará el menú del rol autenticado. [Menú actual del postulante](../src/main/java/pe/edu/magistra/view/DashboardView.java)

### Formulario personal del administrador

- Crear el diálogo `CambiarContrasenaView`, accesible directamente desde **Mi cuenta → Cambiar mi contraseña**, fuera del listado de usuarios. Al ingresar con la clave inicial, el panel abrirá este formulario. Se recomienda completar el cambio en ese primer acceso. Si se pospone, se volverá a ofrecer al ingresar. La opción seguirá disponible para cambios posteriores.
- Pedir **Contraseña actual**, **Nueva contraseña** y **Confirmar nueva contraseña**. `AuthController.cambiarMiContrasena` tomará el ID de la sesión y verificará la clave actual con `PasswordUtils.verify`. La clave nueva deberá coincidir con la confirmación, ser distinta de la actual y cumplir el mínimo de seis caracteres que ya exige el proyecto. El valor inicial de cinco caracteres se cargará mediante la migración. [Regla actual de contraseñas](../src/main/java/pe/edu/magistra/controller/AuthController.java)
- El DAO guardará el nuevo hash y `clave_inicial=0` en una sola actualización, condicionada a que la cuenta siga activa, sea administradora y conserve el hash verificado. Mostrar la confirmación al guardarse. Un error de validación, una cancelación o un cambio simultáneo conservarán la contraseña vigente en MariaDB.

## 3. Implementar el CRUD de usuarios

| Acción | Comportamiento esperado |
| --- | --- |
| Listar y buscar | Tabla con nombre completo, nombre de usuario cuando exista, correo, rol, estado y fecha de registro en `dd/MM/yyyy`. Buscar por nombre, apellidos, usuario o correo. Combinar la búsqueda con el filtro Todos, Activos o Inactivos. |
| Crear | Dar de alta un postulante reutilizando las validaciones de nombres, correo y contraseña del registro. Guardar el hash con `PasswordUtils`. |
| Editar | Actualizar los datos del perfil seleccionado por su ID. Al validar el correo, excluir esa misma cuenta. El formulario conservará la contraseña y el nombre de usuario reservado del administrador. Especialidad y región corresponden al postulante. El administrador podrá indicar opcionalmente una nueva contraseña y su confirmación; se guardará como hash y se marcará como no inicial. Si la cuenta está inactiva, mostrará además una acción para reactivarla. |
| Desactivar | Confirmar la cuenta seleccionada y guardar `estado=0`. La siguiente solicitud de acceso quedará rechazada incluso con la contraseña correcta. La baja conservará el historial y el progreso. |
| Reactivar | Guardar `estado=1`, refrescar el listado y permitir el acceso con la contraseña existente. |

Ampliar `UsuarioDAOImpl`, que ya contiene una baja lógica en `eliminar`, con `cambiarEstado` y una búsqueda parametrizada por texto y estado. Seleccionar para el listado únicamente los datos que muestra la tabla. Impedir que el administrador desactive su propia cuenta. Si la baja afecta a un administrador, comprobar bajo bloqueo en la misma transacción que quede otro activo.

La baja de un postulante se hará efectiva en su siguiente inicio de sesión. Una práctica que ya estuviera abierta podrá terminarse y guardarse.

## 4. Implementar el mantenimiento del banco de preguntas

La estructura existente es **categoría → tema → pregunta → alternativas**. El módulo presentará un selector de categoría y tema, una lista de preguntas y un formulario que permita editar la pregunta con todas sus opciones. Las respuestas elegidas por los postulantes se guardan en `respuestas_usuario` y forman parte de sus intentos. [Relaciones del banco y de los intentos](../sql/01_magistra_schema.sql)

| Elemento | Operaciones y reglas |
| --- | --- |
| Categorías | Listar, crear, editar, desactivar y reactivar. Validar nombre obligatorio y único. |
| Temas | Listar, crear, editar y cambiar su estado dentro de la categoría. Esto permite crear una categoría nueva y cargarle preguntas en el mismo flujo. Validar nombre único dentro de esa categoría. |
| Preguntas | Buscar por enunciado y filtrar por categoría, tema y estado. Crear, editar o retirar una pregunta. Validar tema, enunciado y dificultad. Ofrecer los niveles Básica, Intermedia y Avanzada y el campo de explicación existente. |
| Alternativas | Agregar, editar, quitar y reordenar opciones desde el formulario de la pregunta. Exigir al menos dos opciones con texto, posiciones únicas y exactamente una correcta. Usar una selección única para indicar la respuesta correcta. |

Completar las escrituras de `CategoriaDAOImpl` y `TemaDAOImpl`, que hoy lanzan `UnsupportedOperationException`. Ampliar `PreguntaDAO` para el mantenimiento y guardar la pregunta y todas sus alternativas en una sola transacción JDBC. Las nuevas prácticas consultarán preguntas cuyo tema y categoría también estén activos. Esto permite retirar una categoría y volver a habilitarla respetando el estado individual de sus contenidos. [Categorías](../src/main/java/pe/edu/magistra/dao/impl/CategoriaDAOImpl.java) · [Temas](../src/main/java/pe/edu/magistra/dao/impl/TemaDAOImpl.java) · [Preguntas](../src/main/java/pe/edu/magistra/dao/impl/PreguntaDAOImpl.java)

### Qué sucede al corregir una pregunta publicada

Una práctica carga las preguntas al empezar y guarda las respuestas al finalizar. Incluso una pregunta sin respuestas registradas puede formar parte de una práctica en curso. [Flujo de práctica](../src/main/java/pe/edu/magistra/controller/PracticaController.java)

Al editar el contenido de la pregunta o sus alternativas, guardar la versión corregida con nuevos identificadores y retirar la anterior en la misma transacción. Añadir en la migración una referencia opcional `preguntas.id_reemplazo` a la nueva pregunta. La versión retirada quedará disponible para los intentos que la usaron. Solo la última versión podrá editarse o reactivarse. Al guardar, bloquear la fila original y comprobar que sigue siendo la última versión antes de crear el reemplazo.

Adaptar también la carga de preguntas de ejemplo. El script adicional localiza preguntas por nombre de tema y enunciado. Con temas homónimos o dos versiones del mismo enunciado, esa búsqueda puede devolver varias filas. Identificar la categoría, el tema y la pregunta original de la carga, y comprobar que una segunda ejecución respeta las correcciones del administrador. [Carga de preguntas adicionales](../sql/03_preguntas_adicionales.sql)

## 5. Implementar el CRUD de recursos

La tabla `recursos` ya guarda título, descripción, tipo, URL, categoría opcional y estado. Un recurso con `id_categoria` nulo es **General**, como el portal de ejemplo. El módulo administrativo usará esta tabla. La pantalla del postulante ya lista los recursos activos y abre la URL seleccionada. [Esquema y recurso de ejemplo](../sql/01_magistra_schema.sql) · [Vista del postulante](../src/main/java/pe/edu/magistra/view/RecursosView.java)

| Acción | Comportamiento esperado |
| --- | --- |
| Listar y buscar | Mostrar título, tipo, categoría y estado. Buscar por título o descripción y filtrar por tipo, categoría y estado. Incluir la opción General en el filtro de categoría. |
| Crear | Ingresar título, tipo y URL. La descripción y la categoría serán opcionales. Se podrá elegir entre enlace, PDF, guía, video y otro. Un recurso nuevo se creará activo. |
| Editar | Cargar por ID el recurso seleccionado y permitir corregir los datos, incluido sustituir el enlace o cambiar la categoría. |
| Desactivar y reactivar | Confirmar la baja y guardar `estado=0`. Al volver a abrir Recursos, el postulante verá únicamente los activos. El administrador podrá encontrar el recurso inactivo y reactivarlo con el mismo ID. |

Ampliar `RecursoDAO` y su implementación con búsqueda administrativa parametrizada, consulta por ID, alta, edición y cambio de estado. Mantener `listarActivos()` como consulta de la pantalla del postulante. Exponer en `Recurso` el ID, la categoría y el estado que el modelo ya almacena. [Modelo](../src/main/java/pe/edu/magistra/model/Recurso.java) · [DAO de recursos](../src/main/java/pe/edu/magistra/dao/RecursoDAO.java) · [Consultas JDBC actuales](../src/main/java/pe/edu/magistra/dao/impl/RecursoDAOImpl.java)

`AdminRecursosView` presentará el listado y el formulario. `AdminRecursosController` comprobará `exigirAdministradorActivo` en cada operación. Al crear y editar, exigirá un título de hasta 180 caracteres y una URL HTTP o HTTPS absoluta con un servidor válido y de hasta 500 caracteres. La descripción admitirá hasta 500 caracteres.

## 6. Organización del código y verificación de la entrega

Mantener la estructura MVC y DAO. Las vistas Swing recogerán datos y mostrarán resultados. Los controladores `AdminUsuariosController`, `BancoPreguntasController` y `AdminRecursosController` aplicarán los permisos y las reglas de sus módulos. Los DAO concentrarán consultas, mapeos y transacciones. Pasar los DAO por constructor permitirá probar los controladores de forma aislada. Al completar `TemaDAOImpl`, distribuir sus métodos en líneas legibles y usar nombres como `idCategoria` y `sentencia`.

Reutilizar `UI` y `Aviso` para los colores, botones, mensajes y diálogos modales. El panel administrativo se abrirá maximizado y el formulario de edición bloqueará su ventana propietaria hasta cerrarse. [Componentes de interfaz](../src/main/java/pe/edu/magistra/view/UI.java) · [Panel actual](../src/main/java/pe/edu/magistra/view/DashboardView.java)

### Resumen de tareas y pruebas de aceptación

| Tarea en orden de implementación | Prueba de aceptación |
| --- | --- |
| 1. Migrar la base y registrar `admin` | En una copia de la base existente, comprobar que antes de abrir el programa hay una sola cuenta `admin`, activa y con rol `ADMIN`. Probar también una instalación nueva y un conflicto de identificador. Verificar que los datos e intentos de los postulantes se conservan. |
| 2. Adaptar el login, los menús y los permisos | Entrar con `admin` y la contraseña inicial `admin`. Cerrar sesión, entrar como postulante con su correo y comprobar las opciones visibles de cada rol. Verificar que un controlador administrativo rechaza solicitudes de un postulante o de una sesión cerrada. |
| 3. Crear el formulario personal de contraseña | Comprobar que se abre en el primer ingreso y que se puede volver a él desde **Mi cuenta**. Probar una clave actual equivocada, una confirmación distinta y una cancelación. Tras guardar, reiniciar y repetir la migración. Deben mantenerse el ID, el indicador actualizado y la nueva contraseña, y el login debe rechazar la anterior. |
| 4. Implementar el CRUD de usuarios | Buscar un apellido parcial, editar el correo, desactivar la cuenta y probar su contraseña. Intentar registrar el mismo correo, reactivar la cuenta y verificar su acceso e historial. Intentar desactivar al único administrador. |
| 5. Implementar el banco de preguntas | Crear categoría, tema, pregunta y alternativas desde la interfaz. Intentar guardar con cero y con dos respuestas correctas. Simular un fallo al guardar una alternativa y verificar que la transacción revierte todos los cambios. |
| 6. Implementar el CRUD de recursos | Crear un recurso general y otro de una categoría. Localizarlos con el buscador y los filtros, editar un enlace y abrirlo desde la vista del postulante. Verificar que una URL inválida se rechaza, que desactivar y reactivar cambia su visibilidad y que solo una sesión administrativa puede modificarlo. |
| 7. Verificar la compatibilidad con prácticas e historial | Usar un tema de prueba con una sola pregunta. Abrir una práctica y corregir su respuesta correcta desde otra sesión. La práctica abierta debe calificarse con la respuesta original y la siguiente con la nueva. Retirar la categoría debe excluirla de nuevas prácticas y conservar los resultados anteriores. |

Implementar y verificar las entregas en ese orden sobre una base MariaDB de prueba. Ejecutar las pruebas y empaquetar el proyecto con Maven. Para actualizar la instalación existente, respaldar la base, aplicar la migración que registra al administrador y desplegar el JAR compatible con el nuevo login.
