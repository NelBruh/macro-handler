from datetime import datetime, timezone
from typing import Literal
from uuid import uuid4

from pydantic import BaseModel, Field


class Run(BaseModel):
    run_id: str = Field(default_factory=lambda: uuid4().hex)
    macro_id: str
    status: Literal["running", "finished", "failed", "cancelled"] = "running"
    returncode: int | None = None
    output: str = ""
    started_at: datetime = Field(default_factory=lambda: datetime.now(timezone.utc))
    finished_at: datetime | None = None


class RunEvent(BaseModel):
    type: Literal["run_started", "run_finished"]
    run: Run
