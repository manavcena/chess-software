# Chess-software

Proyecto de Ingeniería de Software 2: un sistema cliente-servidor para crear salas de ajedrez, conectar a dos jugadores mediante un código y guardar el histórico de partidas.

La aplicación está dividida en dos módulos Maven independientes (`backend` y `frontend`) comunicados por HTTP/JSON y organizados siguiendo arquitectura hexagonal.

## Qué se necesita

* Java 27 (el código es compatible desde Java 17)
* Maven
* JUnit 5 (para los tests)

No usa frameworks externos ni librerías pesadas: el servidor HTTP usa `com.sun.net.httpserver`, el cliente `java.net.http.HttpClient`, la interfaz está hecha en Swing y la serialización JSON es propia.

## Estructura del repositorio

* `pom.xml`: configuración principal de Maven para los dos módulos.
* `backend/`: servidor HTTP (`BackendMain`), dominio, casos de uso (`RoomService`), puertos y adaptadores (HTTP y fichero JSONL).
* `frontend/`: aplicación de escritorio en Swing (`FrontendMain`), gestión de sesión y replay (`GameSession`), puerto de servicio y cliente HTTP.
* `docs/images/`: capturas del funcionamiento.

## Cómo compilar y ejecutar

Para compilar ambos módulos y lanzar los tests:

```bash
mvn test
```

Para probar la aplicación en local:

1. Arranca el servidor ejecutando `com.chess.backend.BackendMain`. Por defecto escucha en `http://localhost:8080` y guarda los datos en `data/games.jsonl`.
2. Arranca la interfaz ejecutando `com.chess.frontend.FrontendMain`.
3. Si quieres probar dos jugadores en el mismo ordenador, activa *Allow multiple instances* en la configuración de ejecución de `FrontendMain` en IntelliJ y abre una segunda ventana.

Si necesitas cambiar puertos o rutas, puedes usar estas variables de entorno:

* `CHESS_PORT` (por defecto `8080`)
* `CHESS_DATA_FILE` (por defecto `data/games.jsonl`)
* `CHESS_SERVER_URL` (por defecto `http://localhost:8080`)

## Arquitectura de sistemas

El frontend nunca accede al fichero de datos ni valida las reglas del juego por su cuenta: todo pasa por el backend mediante peticiones HTTP con cuerpo JSON.

```text
+--------------------+      HTTP / JSON      +------------------+     JSON Lines     +------------------+
|  Frontend (Swing)  | <-------------------> |  Backend (HTTP)  | <----------------> | data/games.jsonl |
|  uno o más clientes|   /api/health, /rooms |  localhost:8080  |   lectura/escritura|   persistencia   |
+--------------------+                       +------------------+                    +------------------+
```

## Arquitectura hexagonal

### Backend

* **Dominio** (`com.chess.backend.domain`): clases inmutables para el estado de la partida (`Room`, `Board`, `Move`, `MoveHistory`, `MoveResult`, `Piece`, `Square`, `PieceColor`, `PieceType`, `RoomStatus`), `DomainException` y la interfaz `MoveValidator` con su implementación `BasicMoveValidator`.
* **Aplicación** (`com.chess.backend.application`): los casos de uso están en `RoomService`, que implementa los puertos de entrada `RoomCommandPort` y `RoomQueryPort` usando los comandos `CreateRoomCommand`, `JoinRoomCommand` y `MakeMoveCommand`. La persistencia queda abstraída en el puerto de salida `RoomRepositoryPort`.
* **Infraestructura** (`com.chess.backend.infrastructure`): `HttpRoomAdapter` como adaptador de entrada, `FileRoomRepositoryAdapter` como adaptador de salida para escribir en `data/games.jsonl`, `LoggingRoomRepositoryDecorator` para registrar en consola las operaciones del repositorio, `AppConfig` (singleton) y `JsonCodec`.

### Frontend

* **Dominio** (`com.chess.frontend.domain`): modelos inmutables `RoomSnapshot` y `MoveRecord`, y la interfaz `GameStateObserver`.
* **Aplicación** (`com.chess.frontend.application`): `GameSession` gestiona el estado local, los errores que vienen del servidor y el modo replay; `MoveActionCommand` encapsula el envío de movimientos; `ChessServicePort` abstrae la comunicación con el backend.
* **Infraestructura** (`com.chess.frontend.infrastructure`): la interfaz Swing (`ChessBoardFrame` y `ChessBoardPanel`) actúa como adaptador de entrada, `HttpChessClientAdapter` como adaptador de salida HTTP, además de `ClientConfig` (singleton) y `ClientJsonCodec`.

## Contrato HTTP / JSON

| Método | Ruta | Cuerpo | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/health` | - | `200` `{"status":"UP"}` |
| `GET` | `/api/rooms` | - | `200` lista de salas |
| `POST` | `/api/rooms` | `{"playerName":"Alice"}` | `201` sala creada |
| `GET` | `/api/rooms/{code}` | - | `200` estado e histórico de la sala |
| `POST` | `/api/rooms/{code}/join` | `{"playerName":"Bob"}` | `200` sala en `IN_PROGRESS` |
| `POST` | `/api/rooms/{code}/moves` | `{"playerName":"Alice","from":"e2","to":"e4"}` | `200` sala actualizada |

Errores que devuelve el backend:

* `400 BAD_REQUEST`: faltan datos, el JSON está mal formado o la casilla no es válida.
* `404 NOT_FOUND`: la sala o la ruta no existen.
* `409 CONFLICT` / `INVALID_MOVE`: no es tu turno, la sala ya no admite jugadores o el movimiento incumple las reglas implementadas.

## Modelo de datos

Cada línea de `data/games.jsonl` guarda una sala completa en formato JSON:

* `code`: identificador aleatorio de 6 caracteres.
* `status`: `WAITING`, `IN_PROGRESS` o `FINISHED`.
* `whitePlayer`, `blackPlayer`, `turn` y `winner`.
* `board`: posición actual del tablero en notación compacta tipo FEN.
* `createdAt`: fecha y hora de creación (ISO-8601).
* `moves`: array con cada jugada (`number`, `player`, `color`, `from`, `to`, `piece`, `captured`, `playedAt`).

## Conexión de usuarios e idea propia

Para unir a dos usuarios se generan **salas privadas con un código de 6 caracteres**. El anfitrión crea la sala, pulsa *Copy Code* y el segundo jugador entra usando ese código desde otra ventana.

Como aportación propia añadí un **modo replay paso a paso** (`|<`, `<`, `>`, `Live >|`) accesible tanto en partidas en curso como en partidas recuperadas del histórico. `RoomSnapshot` implementa `Iterable<MoveRecord>`, así que `GameSession` recorre los movimientos con un `Iterator` para reconstruir el tablero en cualquier turno. Encaja con el proyecto porque le da utilidad real al histórico guardado en disco: permite revisar cualquier partida desde el principio o comprobar una jugada concreta sin modificar el estado real de la sala en el backend.

## Capturas

### Creación de sala
![Creación de sala](docs/images/img1.png)

### Tablero en partida
![Tablero funcionando](docs/images/img2.png)

### Histórico y modo replay
![Histórico y replay](docs/images/replayMode.png)

## Verificación

* **Backend** (`RoomServiceTest`): pruebas unitarias sustituyendo el fichero por `InMemoryRoomRepositoryAdapter` para comprobar creación, unión, movimientos válidos, errores (`INVALID_MOVE`, `CONFLICT`, `NOT_FOUND`) y un test de persistencia tras reiniciar el repositorio con `@TempDir`.
* **Frontend** (`GameSessionTest`): prueba de la sesión, el patrón Observer y el modo replay usando `FakeChessServiceAdapter`, sin levantar el servidor HTTP.
* **Prueba manual**: backend arrancado en paralelo con dos instancias de `FrontendMain` conectadas a la misma sala, comprobando turnos y persistencia en `data/games.jsonl` al reiniciar el backend.
* **Ejemplo de error comprobado**: al intentar mover un peón de `e2` a `e5` (movimiento ilegal), el backend responde `409 INVALID_MOVE` con `{"error":"INVALID_MOVE","message":"Illegal pawn move"}` y la interfaz muestra el aviso en rojo en la barra inferior sin alterar la partida.

## Límites conocidos

* Se validan los movimientos básicos de cada pieza, capturas, turnos, coronación automática a reina y fin de partida al capturar el rey.
* No están implementados el jaque/jaque mate formal, el enroque ni la captura al paso.
* La persistencia se apoya en un único fichero local (`data/games.jsonl`) con acceso sincronizado en memoria (`synchronized`), suficiente para pruebas locales pero no pensado para alta concurrencia ni despliegue distribuido.
* La actualización entre clientes se hace por *polling* HTTP cada 1,5 segundos en lugar de WebSockets.
