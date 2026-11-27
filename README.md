# Limpieza App

Aplicación móvil Android desarrollada en Kotlin para la administración de productos, control de inventario y gestión de ventas de un negocio de productos de limpieza.

El proyecto utiliza Firebase como servicio backend para la autenticación y persistencia de datos en la nube.

## Características principales

- **Gestión de productos:** registro, consulta, edición y administración de productos.
- **Control de inventario:** consulta de existencias y disponibilidad de productos.
- **Búsqueda de productos:** localización y organización de productos dentro del inventario.
- **Gestión de ventas:** funcionalidades para registrar ventas y administrar las operaciones.
- **Reportes:** consulta de información relacionada con las operaciones del negocio.
- **Autenticación:** integración con Firebase Authentication mediante autenticación anónima.
- **Persistencia en la nube:** almacenamiento y consulta de información utilizando Cloud Firestore.

## Tecnologías utilizadas

- Kotlin
- Android SDK
- Firebase Authentication
- Firebase Cloud Firestore
- Gradle

## Arquitectura y servicios

La aplicación utiliza Firebase como infraestructura backend:

- **Firebase Authentication:** permite autenticar usuarios mediante el proveedor de autenticación anónima.
- **Cloud Firestore:** permite almacenar y consultar la información de los productos y los datos utilizados por la aplicación.

## Requisitos

Para ejecutar el proyecto necesitas:

- Android Studio.
- Android SDK compatible con el proyecto.
- JDK compatible con la versión de Gradle utilizada.
- Una cuenta de Firebase.

## Instalación

1. Clonar el repositorio:

   ```bash
   git clone https://github.com/AbrahamDev950/Limpieza-App.git
   ```

2. Abrir el proyecto desde Android Studio.

3. Configurar Firebase:
   - Crear un proyecto en Firebase Console.
   - Registrar la aplicación Android utilizando el identificador de paquete correspondiente.
   - Descargar el archivo `google-services.json`.
   - Colocar el archivo dentro de la carpeta `app/`.
   - Habilitar Firebase Authentication con el proveedor anónimo.
   - Configurar Cloud Firestore.

4. Sincronizar Gradle y ejecutar la aplicación desde Android Studio.

**Nota:** El archivo `google-services.json` no está incluido en este repositorio. Cada desarrollador debe configurar su propia conexión con Firebase.

## Capturas de pantalla

### Home
![Pantalla principal](docs/screenshots/Home.jpeg)

### Inventario
![Inventario de productos](docs/screenshots/Inventario.jpeg)

### Edición inventario
![Edición de productos](docs/screenshots/EdicionProductoInventario.jpeg)

### Ventas
![Gestión de ventas](docs/screenshots/Carrito.jpeg)

### Panel Cobro
![Panel Cobro](docs/screenshots/PanelCobro.jpeg)

### Registro venta
![Registro venta](docs/screenshots/RegistroVenta.jpeg)

### Reportes
![Reportes](docs/screenshots/Metricas.jpeg)



## Autor

**Abraham**

- GitHub: [@AbrahamDev950](https://github.com/AbrahamDev950)

---

Proyecto desarrollado como parte de mi formación en Ingeniería en Desarrollo de Software.
