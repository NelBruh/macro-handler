import asyncio
from datetime import datetime, timezone
from functools import lru_cache
from pathlib import Path

from macro_handler.core.exceptions import MacroAlreadyRunning, RunNotRunning
from macro_handler.schemas.run_schema import Run

MAX_OUTPUT = 10_000


class RunManager:

    def __init__(self):
        self.runs = {}
        self.running: dict[str, str] = {}  # macro_id -> run_id
        self.processes: dict[str, asyncio.subprocess.Process] = {}  # run_id -> proceso
        self.tasks = set()

    def add(self, run: Run) -> None:
        self.runs[run.run_id] = run

    def get(self, run_id: str) -> Run | None:
        return self.runs.get(run_id)

    def list_runs(self) -> list[Run]:
        return list(self.runs.values())

    async def start(self, macro_id: str, cmd: list[str], cwd: Path) -> Run:
        if macro_id in self.running:
            raise MacroAlreadyRunning(macro_id)
        proc = await asyncio.create_subprocess_exec(
            *cmd,
            cwd=cwd,
            stdin=asyncio.subprocess.DEVNULL,
            stdout=asyncio.subprocess.PIPE,
            stderr=asyncio.subprocess.STDOUT,
        )
        run = Run(macro_id=macro_id)
        self.add(run)
        self.running[macro_id] = run.run_id
        self.processes[run.run_id] = proc
        task = asyncio.create_task(self._watch(run, proc))
        self.tasks.add(task)
        task.add_done_callback(self.tasks.discard)
        return run

    async def cancel(self, run_id: str) -> None:
        proc = self.processes.get(run_id)
        if proc is None or proc.returncode is not None:
            raise RunNotRunning(run_id)
        self.runs[run_id].status = "cancelled"
        # /T mata también los procesos hijos que haya lanzado el script
        killer = await asyncio.create_subprocess_exec(
            "taskkill", "/T", "/F", "/PID", str(proc.pid),
            stdout=asyncio.subprocess.DEVNULL,
            stderr=asyncio.subprocess.DEVNULL,
        )
        await killer.wait()

    async def _watch(self, run: Run, proc: asyncio.subprocess.Process) -> None:
        stdout, _ = await proc.communicate()
        run.output = stdout.decode(errors="replace")[:MAX_OUTPUT]
        run.returncode = proc.returncode
        if run.status != "cancelled":
            run.status = "finished" if proc.returncode == 0 else "failed"
        run.finished_at = datetime.now(timezone.utc)
        self.running.pop(run.macro_id, None)
        self.processes.pop(run.run_id, None)


@lru_cache
def get_run_manager() -> RunManager:
    return RunManager()