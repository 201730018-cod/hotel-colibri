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

## Estado del proyecto (Avance 1)

- [x] Servicio SOAP de **divisas** con su WSDL (`listarMonedas`, `obtenerTipoCambio`, `convertir` y sus Faults)
- [x] Servicio SOAP de **pagos y facturación** con su WSDL (`autorizarPago`, `consultarPago`, `reembolsarPago`, `emitirFactura` y sus Faults)
- [x] API: habitaciones (alta, consulta, modificación, desactivación y disponibilidad)
- [x] API: huéspedes (alta, consulta y modificación)
- [x] API: reservas (crear con reglas 1–5, incluida la de **no traslape**; consultar; listar con filtros)
- [x] API: cotización (`GET /api/v1/reservas/{id}/cotizacion?moneda=USD`) y monedas (`GET /api/v1/divisas`)
- [x] Errores con ProblemDetail (400, 404, 409, 422, 502, 503) sin trazas internas
- [x] Respuestas JSON-LD con vocabulario schema.org
- [x] Documentación OpenAPI (Swagger UI)
- [ ] Pagar (composición divisas + pagos), facturar, cancelar con reembolso, check-in y check-out
- [ ] Colección de Postman con los 18 casos y evidencias

## Estructura

```
hotel-colibri/
├── soap/
│   ├── divisas_service.py      ← servicio SOAP de divisas (puerto 8001)
│   ├── pagos_service.py        ← servicio SOAP de pagos (puerto 8002)
│   └── requirements.txt
├── api/                        ← proyecto Spring Boot (sin la carpeta target/)
│   └── src/main/resources/wsdl/  ← divisas.wsdl y pagos.wsdl
├── docs/
│   ├── arquitectura_y_diseno.pdf
│   ├── hotel-colibri.postman_collection.json
│   ├── evidencias_avance1.pdf  ← capturas del Avance 1 en un solo documento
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

Importar en Postman `docs/hotel-colibri.postman_collection.json` y ejecutar las peticiones en orden. Los casos usan fechas de enero de 2027; si ya pasaron, hay que ajustarlas.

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

_(Completar por el equipo.)_ Se utilizó **Claude (Anthropic)** como asistente para: _[describir, p. ej. generar la estructura inicial del proyecto, revisar el cumplimiento de los contratos SOAP, redactar el borrador del documento de diseño]_. Todo el código fue revisado por el equipo y cada integrante puede explicarlo y modificarlo.
