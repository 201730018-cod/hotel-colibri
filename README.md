# Hotel Colibrí · Sistema de reservas con servicios SOAP y una API REST

Proyecto final de **Arquitectura Orientada a Servicios**.

La API REST del hotel gestiona habitaciones, huéspedes y reservas en MySQL y actúa como **fachada** de dos sistemas heredados expuestos como servicios SOAP: **divisas** y **pagos y facturación**. El cliente solo habla con la API REST.

```
Cliente (Postman) ──HTTP/JSON-LD──▶ API REST :8080 ──SOAP──▶ Divisas :8001
                                         │          └──SOAP──▶ Pagos   :8002
                                         └──JDBC──▶ MySQL :3306
```

## Integrantes

| Integrante | Aportaciones principales |
|---|---|
| Jack Brandon Espinosa Nuñez | _(por completar)_ |
| Roberto Lievana Perez | _(por completar)_ |
| Jaqueline Lopez Alvarez | _(por completar)_ |

## Estado del proyecto

- [x] Servicio SOAP de **divisas** con su WSDL (`listarMonedas`, `obtenerTipoCambio`, `convertir` y sus Faults)
- [x] Servicio SOAP de **pagos y facturación** con su WSDL (`autorizarPago`, `consultarPago`, `reembolsarPago`, `emitirFactura` y sus Faults)
- [x] API: habitaciones (alta, consulta, modificación, desactivación y disponibilidad)
- [x] API: huéspedes (alta, consulta y modificación)
- [x] API: reservas (crear con las reglas 1–5, incluida la de **no traslape**; consultar; listar con filtros)
- [x] API: cotización (`GET /api/v1/reservas/{id}/cotizacion?moneda=USD`) y monedas (`GET /api/v1/divisas`)
- [x] API: **ciclo de vida completo**: pagar (composición divisas + pagos), facturar, cancelar con reembolso, check-in y check-out
- [x] Errores con ProblemDetail (400, 404, 409, 422, 502, 503) sin trazas internas
- [x] Respuestas JSON-LD con vocabulario schema.org
- [x] Documentación OpenAPI (Swagger UI)
- [x] Colección de Postman con los **18 casos** (cada uno con su respuesta guardada como ejemplo) y evidencias

## Recursos de la API

Base: `http://localhost:8080/api/v1`

| Método | URI | Descripción |
|---|---|---|
| GET | `/habitaciones` | Lista las habitaciones |
| GET | `/habitaciones?entrada=2027-01-15&salida=2027-01-18&huespedes=2` | Habitaciones disponibles |
| GET · PUT · DELETE | `/habitaciones/{numero}` | Consultar, modificar, desactivar (o eliminar si no tiene reservas) |
| POST | `/habitaciones` | Alta de habitación |
| GET · POST | `/huespedes` · GET · PUT `/huespedes/{id}` | Huéspedes |
| POST | `/reservas` | Crear reserva (201 + Location, estado PENDIENTE) |
| GET | `/reservas?estado=PENDIENTE&huespedId=1` | Listar reservas con filtros opcionales |
| GET | `/reservas/{id}` | Consultar reserva (JSON-LD `LodgingReservation`) |
| GET | `/divisas` | Monedas disponibles |
| GET | `/reservas/{id}/cotizacion?moneda=USD` | Cotizar en otra moneda |
| POST | `/reservas/{id}/pago` | Pagar `{"moneda":"USD","tokenTarjeta":"tok_aprobada"}` → CONFIRMADA |
| GET | `/reservas/{id}/pago` | Estado del pago en el servicio de pagos |
| POST | `/reservas/{id}/factura` | Facturar `{"rfc":"XAXX010101000","razonSocial":"..."}` |
| POST | `/reservas/{id}/cancelacion` | Cancelar (si estaba CONFIRMADA, reembolsa el pago) |
| POST | `/reservas/{id}/llegada` | Check-in: CONFIRMADA → EN_CURSO |
| POST | `/reservas/{id}/salida` | Check-out: EN_CURSO → FINALIZADA |

Cualquier transición de estado no permitida responde **409 Conflict**.

## Estructura

```
hotel-colibri/
├── soap/
│   ├── divisas_service.py      ← servicio SOAP de divisas (puerto 8001)
│   ├── pagos_service.py        ← servicio SOAP de pagos (puerto 8002)
│   └── requirements.txt
├── api/                        ← proyecto Spring Boot (sin la carpeta target/)
│   ├── src/main/java/mx/hotelcolibri/api/
│   │   ├── controller/         ← endpoints REST (HabitacionController, ReservaController, CicloReservaController...)
│   │   ├── service/            ← reglas de negocio (HabitacionService, ReservaService, CicloReservaService...)
│   │   ├── repository/         ← acceso a MySQL con Spring Data JPA
│   │   ├── entity/             ← entidades JPA y enums (Habitacion, Huesped, Reserva, EstadoReserva...)
│   │   ├── dto/                ← cuerpos de las peticiones con sus validaciones (ReservaRequest, PagoRequest...)
│   │   ├── soap/               ← clientes de los servicios SOAP (DivisasClient, PagosClient)
│   │   ├── error/              ← traducción de errores a ProblemDetail
│   │   ├── semantica/          ← conversión a JSON-LD (schema.org)
│   │   └── config/             ← configuración de los clientes SOAP y datos iniciales
│   └── src/main/resources/wsdl/  ← divisas.wsdl y pagos.wsdl
├── docs/
│   ├── arquitectura_y_diseno.pdf
│   ├── hotel-colibri.postman_collection.json  ← los 18 casos con sus respuestas de ejemplo
│   ├── evidencias_18_casos.pdf ← petición y respuesta de cada caso de prueba
│   ├── evidencias_avance1.pdf  ← capturas del Avance 1
│   └── evidencias/             ← capturas de Postman
└── README.md
```

## Requisitos

- **Python 3.11** (spyne 2.14 no funciona con Python 3.12 o posterior)
- **Java 21** (JDK)
- **MySQL 8 o posterior** en el puerto 3306
- Postman

## 1. Base de datos (MySQL)

No hay que crear la base de datos a mano: la API la crea sola (`hotel_colibri`) al arrancar, junto con las tablas y las habitaciones iniciales (101, 102 y 201).

Las credenciales **no están en el repositorio**: se leen de variables de entorno. En PowerShell, antes de arrancar la API:

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = "tu_contraseña"
```

Variables opcionales: `DB_HOST` (localhost), `DB_PORT` (3306), `DB_NAME` (hotel_colibri), `DIVISAS_URL` (http://localhost:8001/), `PAGOS_URL` (http://localhost:8002/).

## 2. Servicios SOAP

Una sola vez, dentro de `soap/`:

```powershell
py -3.11 -m venv venv
.\venv\Scripts\activate
pip install -r requirements.txt
```

Arrancar cada servicio en su propia terminal (con el `venv` activado):

```powershell
python divisas_service.py     # WSDL: http://localhost:8001/?wsdl
python pagos_service.py       # WSDL: http://localhost:8002/?wsdl
```

## 3. API REST

Dentro de `api/` (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

- API: http://localhost:8080/api/v1
- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI (JSON): http://localhost:8080/v3/api-docs

Para probar **sin MySQL** (base de datos en memoria que se borra al apagar):

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```

Las clases del cliente SOAP se **generan a partir de los WSDL** al compilar (plugin `jaxb-maven-plugin`, en `target/generated-sources/`).

## 4. Pruebas

1. Importar en Postman `docs/hotel-colibri.postman_collection.json`.
2. Partir de una base de datos **vacía**, porque los casos suponen que las reservas se numeran desde 1. En MySQL: `DROP DATABASE hotel_colibri;` y reiniciar la API.
3. Ejecutar la carpeta **"18 casos obligatorios (sección 8)"** en orden, de arriba a abajo. Se puede hacer una por una o con **Run folder** (Collection Runner).
4. Antes del **caso 18**, detener `divisas_service.py` con `Ctrl + C`.

Cada petición tiene guardada como **ejemplo** la respuesta obtenida, y en `docs/evidencias_18_casos.pdf` está la petición y la respuesta de cada caso. Los casos usan fechas de enero a marzo de 2027; si ya pasaron, hay que ajustarlas.

Ejemplo para crear una reserva:

```http
POST http://localhost:8080/api/v1/reservas
Content-Type: application/json

{
  "numeroHabitacion": "102",
  "fechaEntrada": "2027-01-15",
  "fechaSalida": "2027-01-18",
  "numHuespedes": 2,
  "huesped": { "nombre": "Ana Torres", "email": "ana@correo.mx", "telefono": "5512345678" }
}
```

## Uso de inteligencia artificial

**Herramienta:** Claude (Anthropic), usado como asistente de programación dentro de la aplicación Claude Code.

**Para qué se usó:**

| Parte del proyecto | Uso de la IA |
|---|---|
| Servicios SOAP (`soap/`) | Generar el código de `divisas_service.py` y `pagos_service.py` a partir de los contratos de la sección 5 del proyecto (operaciones, tipos obligatorios, reglas y Faults) |
| API REST (`api/`) | Generar la estructura del proyecto Spring Boot: entidades JPA, repositorios, servicios con las reglas de negocio, controladores, clientes SOAP a partir de los WSDL y el manejo de errores con ProblemDetail |
| Semántica | Proponer el mapeo de las respuestas JSON al vocabulario de schema.org (JSON-LD) |
| Documentación | Redactar el borrador del documento de arquitectura y diseño, este README y la colección de Postman |
| Pruebas | Ejecutar pruebas de los servicios y de la API para verificar los resultados esperados de la sección 8 |
| Aprendizaje | Explicar conceptos (SOAP, WSDL, Faults, REST, JPA, JSON-LD) y resolver errores de configuración del entorno |

**Qué hizo el equipo:** definió los requisitos a partir del documento del proyecto, revisó y probó el código, ejecutó los casos de prueba en Postman, generó las evidencias y tomó las decisiones de diseño. Cada integrante revisó el código y puede explicarlo y modificarlo en la defensa.
.