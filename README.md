# Préstamos de biblioteca

[![Pruebas](https://github.com/gerardogarciarodriguez110907/Libreria/actions/workflows/pruebas.yml/badge.svg)](https://github.com/gerardogarciarodriguez110907/Libreria/actions/workflows/pruebas.yml)

API REST para administrar los préstamos de una biblioteca: controla los ejemplares disponibles, limita los préstamos por lector y suspende a quien devuelve tarde.

**Tecnologías:** Java 21 · Spring Boot 4 · Spring Data JPA · MySQL · Swagger (OpenAPI) · JUnit 5

## Reglas de negocio

- Un lector puede tener hasta **3** préstamos activos, o **5** con membresía premium.
- Cada préstamo dura **14 días** y descuenta un ejemplar del libro.
- Renovar agrega **7 días**. No se puede renovar un préstamo atrasado o ya devuelto.
- Devolver tarde **desactiva al lector**, que no puede pedir más libros hasta que lo rehabiliten.

## Endpoints

| Método | Ruta | Qué hace |
|---|---|---|
| POST | `/api/lectores` | Registra un lector |
| PUT | `/api/lectores/rehabilitar/{id}` | Reactiva a un lector suspendido |
| POST | `/api/libros` | Registra un libro |
| POST | `/api/prestamos/solicitar` | Solicita un préstamo |
| PUT | `/api/prestamos/devolver/{id}` | Devuelve un libro |
| PUT | `/api/prestamos/renovar/{id}` | Renueva un préstamo |
| GET | `/api/prestamos/lector/{lectorId}/activos` | Lista los préstamos activos de un lector |

### Ejemplo

Primero registra un lector con `POST /api/lectores`. Solo `nombre` es obligatorio:

```json
{ "nombre": "Ana", "activo": true, "membresiaPremium": false }
```

Luego un libro con `POST /api/libros`:

```json
{ "titulo": "Pedro Páramo", "ejemplaresDisponibles": 2 }
```

Y solicita el préstamo con `POST /api/prestamos/solicitar`:

```json
{ "lectorId": 1, "libroId": 1 }
```

Respuesta `201 Created`:

```json
{
  "id": 1,
  "lectorId": 1,
  "nombreLector": "Ana",
  "libroId": 1,
  "tituloLibro": "Pedro Páramo",
  "fechaPrestamo": "2026-10-21",
  "fechaDevolucionMaxima": "2026-11-04",
  "estado": "PRESTADO"
}
```

Si se incumple una regla, responde `400`; si el lector, el libro o el préstamo no existe, `404`. Ambos incluyen un mensaje con el motivo.

## Cómo ejecutarlo

Necesitas Java 21 y MySQL en `localhost:3306`.

```bash
git clone https://github.com/gerardogarciarodriguez110907/Libreria.git
cd Libreria
./mvnw spring-boot:run
```

En Windows, usa `.\mvnw.cmd spring-boot:run`. La base de datos `base1c` se crea sola.

Por defecto se conecta con el usuario `root` y la contraseña `root`. Si los tuyos son otros, define las variables de entorno `SPRING_DATASOURCE_USERNAME` y `SPRING_DATASOURCE_PASSWORD` antes de iniciar.

Con la API en marcha, puedes probarla desde el navegador en **http://localhost:33666/swagger-ui/index.html**.

## Pruebas

```bash
./mvnw test
```

Recorren la API completa, desde la petición HTTP hasta la base de datos, y cubren las reglas de negocio y los errores. Usan una base en memoria, así que no necesitan MySQL. GitHub Actions las ejecuta en cada pull request y en cada cambio a `main`.

## Estructura

```
src/main/java/utez/edu/mx/Prestamos_Libro/
├── controller/   # Endpoints REST
├── service/      # Reglas de negocio
├── repository/   # Acceso a datos con Spring Data JPA
├── model/        # Entidades: Lector, Libro y Prestamo
├── dto/          # Datos de entrada y salida
└── exception/    # Errores y su respuesta HTTP
```

## Limitaciones conocidas

- El estado `VENCIDO` no se asigna automáticamente al pasar la fecha límite; el retraso se detecta al renovar o devolver.
- No tiene autenticación.

## Autor

Gerardo García Rodríguez ([@gerardogarciarodriguez110907](https://github.com/gerardogarciarodriguez110907))
