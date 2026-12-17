import os

import uvicorn
from fastapi import FastAPI
from macro_handler.api.macros_route import router


app = FastAPI(title="macro-handler")
app.include_router(router)


def main() -> None:
    uvicorn.run(
        app,
        host=os.environ.get("MACRO_HOST", "127.0.0.1"),
        port=int(os.environ.get("MACRO_PORT", "8766")),
    )


if __name__ == "__main__":
    main()