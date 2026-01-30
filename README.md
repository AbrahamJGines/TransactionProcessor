
# Transaction Processor

## Desiciones de Diseño

### Base de Datos `H2`

- Se utilizó H2 Database para este reto técnico por su capacidad de ejecutarse in-memory, facilitando la portabilidad y revisión inmediata sin dependencias externas.


### Estrategia de Concurrencia
Para garantizar que no se pierda dinero ni existan inconsistencias ante peticiones simultáneas (Race Conditions), se implementaron tres capas de seguridad:

- Pessimistic Locking (SELECT ... FOR UPDATE): En el UserRepository, se utiliza la anotación @Lock(LockModeType.PESSIMISTIC_WRITE). Esto bloquea la fila del usuario en la base de datos desde el momento de la lectura hasta que la transacción finaliza. Si dos pagos llegan al mismo tiempo, el segundo debe esperar a que el primero libere el bloqueo, garantizando que siempre se trabaje con el saldo real.

- Transacciones ACID: Todo el flujo de validación, descuento y registro está envuelto en una anotación @Transactional. Esto asegura la Atomicidad: o se ejecutan todos los pasos del pago, o no se ejecuta ninguno (Rollback), evitando saldos "en el limbo".

- Check Constraints: Se definió a nivel de base de datos un constraint CHECK (balance >= 0). Esta es la última línea de defensa: la base de datos rechazará cualquier operación que resulte en un saldo negativo, independientemente de errores en el código.


### Explicación del Diagrama
Se optó por una arquitectura monolitica basada en Spring Boot 3 y Java 21 por las siguientes razones:

- Virtual Threads (Java 21): Permiten manejar miles de solicitudes concurrentes con un consumo de recursos mínimo, ideal para un procesador de pagos que debe escalar ante picos de demanda.

- Separación de Responsabilidades: El uso de DTOs (Records) inmutables y una capa de servicio clara asegura que la lógica de negocio esté aislada de la infraestructura.


## Running Tests

Para las pruebas de concurrencia, se creo un test en la clase ConcurrencyTest, el cual simulamos varias transacciones simultaneas, y tenemos el correcto control de una alta concurrencia, liberando cada hilo y asignandole una nueva tarea encolada.

```bash
  mvn clean test
```


## Run Locally

Start the server

```bash
  mvn spring-boot:run
```

Uri

```bash
  http://localhost:8081/payment
```

Run a test

```bash
{
  "userId": 1,
  "amount": 100.00,
  "currency": "PEN",
  "merchantId": 500,
  "paymentId": "a1b2c3d4-e5f6-7890-1234-567890abcdef"
}
```

