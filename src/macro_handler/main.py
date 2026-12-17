from fastapi import FastAPI
from macro_handler.api.macros_route import router


app = FastAPI(title="macro-handler")
app.include_router(router)