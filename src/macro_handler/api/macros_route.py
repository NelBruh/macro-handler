from fastapi import APIRouter, Depends, HTTPException

from macro_handler.core.exceptions import (
    InvalidMacroArgs,
    MacroAlreadyRunning,
    MacroNotFound,
    RunNotRunning,
)
from macro_handler.core.security import check_token
from macro_handler.schemas.macros_schema import MacroInfo, RunRequest, RunResult
from macro_handler.schemas.run_schema import Run
from macro_handler.services.macro_service import MacroService
from macro_handler.services.run_manager import RunManager, get_run_manager

router = APIRouter(prefix="/macros", tags=["macros"], dependencies=[Depends(check_token)])

@router.get("")
async def list_macros() -> list[MacroInfo]:
    return MacroService().list_macros()

@router.post("")
async def execute_macro(request: RunRequest) -> RunResult:
    try:
        run = await MacroService().execute_macro(request)
    except MacroNotFound:
        raise HTTPException(status_code=404, detail="Macro not found")
    except InvalidMacroArgs as e:
        raise HTTPException(status_code=400, detail=str(e))
    except MacroAlreadyRunning:
        raise HTTPException(status_code=409, detail="Macro already running")
    return RunResult(run_id=run.run_id)

@router.get("/runs")
async def list_runs(manager: RunManager = Depends(get_run_manager)) -> list[Run]:
    return manager.list_runs()

@router.post("/runs/{run_id}/cancel", status_code=204)
async def cancel_run(run_id: str, manager: RunManager = Depends(get_run_manager)) -> None:
    if manager.get(run_id) is None:
        raise HTTPException(status_code=404, detail="Run not found")
    try:
        await manager.cancel(run_id)
    except RunNotRunning:
        raise HTTPException(status_code=409, detail="Run is not running")

@router.get("/runs/{run_id}")
async def get_run(run_id: str, manager: RunManager = Depends(get_run_manager)) -> Run:
    run = manager.get(run_id)
    if run is None:
        raise HTTPException(status_code=404, detail="Run not found")
    return run
