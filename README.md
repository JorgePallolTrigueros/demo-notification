# demo-notification

Servicio de campañas y notificaciones de la tienda. Calcula precios por usuario, procesa mensajes de cuentas, inventario y facturación y genera facturas PDF en memoria. Usa Java 17, Spring Boot 3.5 y el wrapper de Gradle del repositorio.

## Probar la demo local

Instala un JDK 17 o 21. Abre PowerShell en la raíz y ejecuta estos comandos.

```powershell
.\gradlew.bat test bootJar
.\gradlew.bat bootRun
```

En Linux y macOS sustituye `.\gradlew.bat` por `sh ./gradlew`. La primera compilación descarga Gradle y las dependencias.

Abre [el estado del servicio](http://127.0.0.1:8082/) o [Swagger UI](http://127.0.0.1:8082/swagger-ui/index.html). La demo escucha en `127.0.0.1:8082`, permite consultar y crear campañas sin clave y carga [dos cuentas y dos productos ficticios](src/main/resources/demo.sql) en H2. La demo crea su propia base en memoria e ignora las URL JDBC heredadas del entorno. **No envía correos ni conecta con ActiveMQ**. Los cambios se pierden al detener el proceso. Usa solo datos ficticios y conserva la dirección local.

Para crear una campaña y consultar las promociones de Ana, abre otra sesión de PowerShell.

```powershell
$api = 'http://127.0.0.1:8082/v1/notification/campaign'
$campana = @{
    name = 'Semana de lectura'
    description = 'Descuento para lectores'
    users = @('ana@example.invalid')
    products = @(1, 2)
    discount = 0.20
    daysDuration = 7
} | ConvertTo-Json
Invoke-RestMethod -Uri $api -Method Post -ContentType 'application/json' -Body $campana
Invoke-RestMethod -Uri "$api/ana@example.invalid"
```

## Contrato HTTP

| Método y ruta | Resultado |
| --- | --- |
| `GET /` | Estado y modo de la aplicación. Esta consulta carece de efectos sobre las colas. |
| `POST /v1/notification/campaign` | Guarda la campaña y devuelve sus datos con `200`. |
| `GET /v1/notification/campaign` | Histórico completo. Añade `?oldCampaigns=false` para consultar solo las vigentes. |
| `GET /v1/notification/campaign/{userId}` | Campañas vigentes para el correo indicado. La lista `users` se limita al usuario consultado. |

El cuerpo JSON usa los campos del ejemplo. La respuesta añade `enabled`, que tiene en cuenta la fecha de vencimiento incluso antes de la revisión programada de cada minuto.

- Indica un nombre, una descripción y una duración de 1 a 365 días. Se admiten hasta 100 destinatarios explícitos y 200 productos existentes, sin duplicados. Las referencias desconocidas o los valores incorrectos se rechazan con `400`.
- En la demo, omitir `users` o indicar `[]` incluye a las dos cuentas de ejemplo. En el perfil externo la lista explícita es obligatoria.
- `discount` es una fracción entre 0 y 1. Usa `0.20` para un 20 %. Se suman los descuentos activos del usuario para cada producto hasta un máximo del 100 %. Se conserva el precio del catálogo.
- Si hay descuento y `products` está vacío, se incluyen todos los productos y se devuelven sus identificadores. Si el catálogo está vacío o supera los 200 productos, selecciona los productos explícitamente. Sin descuento ni productos se crea una campaña informativa.

## Integración con la tienda

El perfil de Spring `externo` usa MySQL, restringe las rutas de campañas mediante la cabecera **`X-Service-Key`** y desactiva Swagger. Comparte `SERVICE_KEY` solo con servicios autorizados. La raíz sigue disponible sin credenciales. Configura los secretos en el entorno del proceso y rota las antiguas claves de correo, mensajería y base de datos que hayan aparecido en el historial.

| Variables | Finalidad |
| --- | --- |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión JDBC a la base compartida de la tienda. |
| `SERVICE_KEY` | Clave de servicio no vacía, común a los consumidores de campañas. |
| `MAIL_ENABLED` | Vale `false` por defecto. Solo `true` en el perfil externo activa SMTP y los consumidores JMS. |
| `ACTIVEMQ_URL`, `ACTIVEMQ_USER`, `ACTIVEMQ_PASSWORD` | Conexión al broker cuando se activan los envíos. |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD` | Servidor de correo con STARTTLS obligatorio. El puerto predeterminado es 587. El usuario SMTP debe ser la dirección remitente. |
| `STOCK_EMAIL` | Buzón que recibe los avisos de inventario. |
| `RESET_URL` | URL base HTTPS de recuperación. Para desarrollo se admite `http://127.0.0.1:8083/reset-password`. Se añade el token como segmento de la ruta. |
| `CORS_ORIGIN` | Origen de la interfaz de la demo local, por defecto `http://localhost:4200`. |

### Preparar MySQL

1. Prepara la base compartida con las tablas de usuarios y productos. El servicio utiliza `user.email` y los mapeos de [producto](src/main/java/com/shoppingcart/notification/dao/entity/ProductEntity.java) y [categoría](src/main/java/com/shoppingcart/notification/dao/entity/CategoryEntity.java).
2. Si faltan las tres tablas de campañas en una base nueva, revisa [sql/campaign.sql](sql/campaign.sql) y comprueba tipos e intercalaciones de las claves. Desde el cliente MySQL, con la base seleccionada y el directorio de trabajo en la raíz del proyecto, ejecuta `SOURCE sql/campaign.sql`. Si ya hay datos, haz una copia y prepara una migración específica. La aplicación deja el esquema intacto al arrancar.
3. Configura el acceso de la aplicación con lectura de los datos necesarios y permisos de escritura en `campaign`, `user_campaign` y `product_campaign`. Empieza con el envío desactivado y ejecuta `java -jar build/libs/demo-notification-0.0.1-SNAPSHOT.jar --spring.profiles.active=externo`.

### Correo y colas

Con los envíos activos, los consumidores esperan mensajes JMS de texto con JSON y la propiedad `_type`. Aceptan el nombre de clase completo o simple del tipo correspondiente. Ajusta las colas a las de los productores y limita la publicación en el broker a esos servicios.

| Cola predeterminada | Variable | Contenido |
| --- | --- | --- |
| `demo.queue` | `INVOICE_QUEUE` | `InvoiceShoppingCart` con correo, fecha ISO con zona, productos, subtotales, impuestos y total. Se adjunta un PDF. |
| `product.low-stock.queue` | `PRODUCT_LOW_STOCK_QUEUE` | `ProductDto` con nombre y cantidad. El destinatario es `STOCK_EMAIL`. |
| `password-recovery-queue` | `PASSWORD_RECOVERY_QUEUE` | `UserDto` con correo, nombre y token de recuperación. |
| `password-changed-queue` | `PASSWORD_CHANGED_QUEUE` | `UserDto` con correo y nombre. |

Los mensajes incompatibles se descartan. Las imágenes de las galerías se omiten para evitar descargas de direcciones recibidas por JMS. El correo de campaña se prepara por destinatario y se intenta entregar tras confirmar la transacción. Un fallo SMTP deja la campaña guardada y registra un aviso. Las campañas carecen de reintento automático. Para los mensajes JMS, configura los reintentos y la cola de errores del broker.

## Qué se ha probado

Las pruebas de [src/test](src/test/java/com/shoppingcart/notification) cubren la API, el acceso con clave, las fechas, los descuentos, la confirmación y reversión de transacciones, el contenido de mensajes y la generación de PDF. El script de tablas se comprueba en H2 en modo de compatibilidad. Las pruebas usan H2, mensajes en memoria y conexiones simuladas con los consumidores detenidos. El informe queda en `build/reports/tests/test/index.html`.

Quedan por verificar el esquema en MySQL real y la integración con un broker y un servidor de correo de pruebas antes de habilitar envíos.
