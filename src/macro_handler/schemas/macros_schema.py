from typing import Literal

from pydantic import BaseModel


class MacroArg(BaseModel):
    name: str
    type: Literal["str", "int", "float", "bool"]


class MacroInfo(BaseModel):
    id: str
    name: str
    folder: str
    args: list[MacroArg] = []
    description: str | None = None


class RunRequest(BaseModel):
    macro_id: str
    args: dict[str, str] = {}


class RunResult(BaseModel):
    run_id: str