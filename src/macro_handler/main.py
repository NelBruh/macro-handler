import os
import sys
import threading

import uvicorn
from fastapi import FastAPI
from macro_handler.api.macros_route import router
from macro_handler.tray import run_tray


app = FastAPI(title="macro-handler")
app.include_router(router)


def main() -> None:
    host = os.environ.get("MACRO_HOST", "127.0.0.1")
    port = int(os.environ.get("MACRO_PORT", "8766"))
    # Sin consola (.exe en modo ventana) no hay stdout y el logging por defecto falla.
    log_config = None if sys.stdout is None else uvicorn.config.LOGGING_CONFIG

    server = uvicorn.Server(uvicorn.Config(app, host=host, port=port, log_config=log_config))
    thread = threading.Thread(target=server.run, daemon=True)
    thread.start()

    run_tray(host, port, on_quit=lambda: setattr(server, "should_exit", True))
    thread.join(timeout=5)


if __name__ == "__main__":
    main()
