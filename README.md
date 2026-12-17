# macro-handler

Servicio personal para lanzar scripts ("macros") en el PC desde el móvil. El móvil envía una
petición HTTP por [Tailscale](https://tailscale.com/) y el PC ejecuta el script correspondiente,
guarda su salida y permite consultar el resultado.

Proyecto de aprendizaje: se prioriza que sea sencillo y comprensible.

## Cómo funciona

```
Móvil (app Android) ── HTTP por Tailscale ──► Servidor FastAPI (PC) ──► script de macros/
```

- Cualquier fichero que se copie en `macros/` (admite subcarpetas) es un macro. No hay que
  tocar el código ni reiniciar el servidor.
- Ejecutar un macro es asíncrono: el servidor responde enseguida con un `run_id` y, cuando el
  script termina, guarda su estado y su salida para consultarlos.

## Requisitos

- Python 3.14 o superior y [uv](https://docs.astral.sh/uv/)
- Tailscale en el PC y en el móvil, con la misma cuenta
- Android Studio, para la app (carpeta `android/`)

## Puesta en marcha del servidor

```bash
uv sync
```

Crea un fichero `.env` en la raíz (no se sube a git):

```
MACRO_TOKEN=<cadena larga y aleatoria>
# Opcional: ruta absoluta de la carpeta de macros (por defecto, macros/)
MACRO_PATH=
```

Para generar el token:

```bash
python -c "import secrets; print(secrets.token_urlsafe(32))"
```

Arrancar el servidor, escuchando solo en la IP de Tailscale del PC:

```bash
uv run uvicorn macro_handler.main:app --host <IP-de-Tailscale> --port 8766
```

La documentación interactiva queda en `http://<IP-de-Tailscale>:8766/docs` (el botón
**Authorize** acepta el token).

> No uses `--workers` con más de 1: el registro de ejecuciones vive en memoria del proceso.

## Usar el .exe

Como alternativa a `uv run`, el servidor se puede empaquetar en un solo ejecutable de Windows
(PyInstaller):

```bash
uv run pyinstaller --onefile --noconsole --name macro-handler --paths src --collect-submodules uvicorn src/macro_handler/main.py
```

El resultado queda en `dist/macro-handler.exe`; la carpeta `releases/` (no se sube a git) guarda
la copia lista para usar junto al APK. Para ejecutarlo, en la misma carpeta que el `.exe`:

- Un fichero `.env` (hay una plantilla en `releases/.env.example`) con `MACRO_TOKEN`,
  `MACRO_HOST` (la IP de Tailscale del PC) y `MACRO_PORT`.
- Una carpeta `macros/` con los scripts.
- Para los macros `.py`, `MACRO_PYTHON` con la ruta de un `python.exe` real. El `python` del
  PATH suele ser el atajo de la Microsoft Store, que no sirve.

Se abre haciendo doble clic en `macro-handler.exe`. No abre ventana: aparece un icono en la
bandeja del sistema (puede estar bajo la flecha ^). Con el botón derecho se puede abrir la
documentación (`/docs`) o salir, que apaga el servidor. Si falta el token, un cuadro de mensaje
avisa de qué falta y el programa se cierra.

## API

Todas las rutas exigen la cabecera `Authorization: Bearer <MACRO_TOKEN>`.

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/macros` | Lista los macros: `id`, `name`, `folder`, `args`, `description` |
| `POST` | `/macros` | Lanza un macro. Body: `{"macro_id": "...", "args": {...}}`. Devuelve `{"run_id": "..."}` |
| `GET` | `/macros/runs` | Lista las ejecuciones |
| `GET` | `/macros/runs/{run_id}` | Estado y salida de una ejecución |
| `POST` | `/macros/runs/{run_id}/cancel` | Cancela una ejecución en curso (mata el proceso y sus hijos). Devuelve `204` |

Ejemplo:

```bash
curl -X POST http://<IP>:8766/macros \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"macro_id": "test.bat", "args": {"nombre": "Ana", "veces": "3"}}'
```

Una ejecución (`Run`) tiene: `run_id`, `macro_id`, `status`, `returncode`, `output`,
`started_at` y `finished_at`.

| `status` | Significado |
|---|---|
| `running` | El script sigue ejecutándose |
| `finished` | Terminó con código de salida 0 |
| `failed` | Terminó con un código distinto de 0 |
| `cancelled` | Se canceló con `/cancel` antes de terminar |

Un macro solo puede tener una ejecución en curso a la vez: si ya está en `running`, volver a
lanzarlo da `409`.

Errores: `401` token incorrecto, `404` macro o ejecución inexistente, `400` argumentos
inválidos (falta alguno, sobra alguno, tipo incorrecto o caracteres prohibidos), `409` el macro
ya se está ejecutando (o, al cancelar, la ejecución ya no está en curso).

## Escribir un macro

Un macro es un fichero en `macros/`. Su `id` es la ruta relativa con barras (`audio/volumen.py`).
Los ficheros y carpetas que empiezan por `_` se ignoran.

Se ejecuta según su extensión: `.py` con el Python del servidor, `.ps1` con PowerShell, `.bat` y
`.cmd` con `cmd`. Cualquier otra extensión se intenta ejecutar directamente.

### Cabecera con argumentos y descripción

La primera línea es `args: nombre:tipo, ...` (tipos: `str`, `int`, `float`, `bool`) y las
siguientes forman la descripción, que puede tener varias líneas. Con `args:` vacío no hay
argumentos.

- **`.py`**: va en el docstring del módulo.
- **`.bat`, `.cmd`, `.ps1`**: son los comentarios del principio (`REM`, `::` o `#`), antes de
  cualquier otra línea (también antes de `@echo off`).

```python
"""args: nombre:str, veces:int
Saluda varias veces.
"""
import sys

nombre, veces = sys.argv[1], int(sys.argv[2])
```

```bat
REM args: nombre:str, veces:int
REM Saluda varias veces.
@echo off
echo hola %1, veces: %2
```

Los argumentos llegan al script **por posición**, en el orden declarado en `args:`. Los
booleanos se pasan como `true` o `false`.

## Seguridad

- El token protege todas las rutas. El tráfico va cifrado por el túnel de Tailscale, y el
  servidor debe escuchar solo en la IP de Tailscale.
- Los macros se buscan por `id` entre los ficheros que hay en disco; nunca se construye una
  ruta con texto de la petición.
- Los procesos se lanzan con una lista de argumentos, sin `shell=True`. En `.bat` y `.cmd` se
  rechazan los argumentos con `& | < > ^ % " !` y saltos de línea.
- La salida de cada ejecución se recorta a 10 000 caracteres y el registro se pierde al
  reiniciar el servidor.

## Estructura

```
src/macro_handler/
├── api/        rutas FastAPI (delegan en los servicios)
├── services/   listado de macros, validación de argumentos y registro de ejecuciones
├── schemas/    modelos Pydantic de entrada y salida
├── core/       configuración, excepciones y seguridad
└── main.py     aplicación FastAPI
macros/         scripts que puede ejecutar el servidor
android/        app Android (Kotlin + Jetpack Compose)
```

## App Android

Está en `android/` (Kotlin, Jetpack Compose, OkHttp y kotlinx-serialization). Se conecta por HTTP
sin cifrar, porque el cifrado lo aporta Tailscale. Hay que usar un móvil real con Tailscale; el
emulador no llega a la red del PC.

### Qué hace

- Muestra los macros en una rejilla de dos columnas, agrupados por carpetas plegables.
- Al tocar un macro se abre un formulario con un campo por argumento (texto, teclado numérico
  para `int` y `float`, interruptor para `bool`) y un botón para ejecutarlo.
- Cada macro enseña el estado de su última ejecución (ejecutando, terminado, fallido o
  cancelado). Mientras se ejecuta no se puede volver a lanzar y aparece un botón para cancelarlo.
- El estado no se actualiza solo: se refresca al abrir la app, al lanzar o cancelar un macro, y
  con el botón ↻.

### Primera vez

1. Arranca el servidor en el PC y comprueba que `http://<IP>:8766/docs` abre desde el navegador
   del móvil (con Tailscale activo). Si no carga, permite el puerto 8766 en el firewall de Windows.
2. Instala la app con Android Studio (móvil por USB con depuración activada y botón **Run**) o
   copiando `android/app/build/outputs/apk/debug/app-debug.apk` al móvil.
3. En la pantalla de ajustes escribe la IP de Tailscale del PC, el puerto y el `MACRO_TOKEN`. Se
   guardan en el móvil; se pueden cambiar después con **⚙ Ajustes**.

El APK no lleva ningún dato del servidor dentro, así que sirve para cualquier persona con su
propio servidor y token.

## Pendiente

- Ver la salida de una ejecución desde la app.
- Límite del historial de ejecuciones.
- Controlar el caso de un intérprete que no existe y de un `.py` con errores de sintaxis.
- Avisos al terminar un macro (WebSocket y notificaciones), descartados por ahora.
