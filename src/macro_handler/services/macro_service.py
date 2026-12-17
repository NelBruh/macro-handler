import ast
from pathlib import Path
import sys

from macro_handler.core.config import settings
from macro_handler.core.exceptions import InvalidMacroArgs, MacroNotFound
from macro_handler.schemas.macros_schema import MacroArg, MacroInfo, RunRequest
from macro_handler.schemas.run_schema import Run
from macro_handler.services.run_manager import get_run_manager

class MacroService:

    INTERPRETERS = {
    ".py": [settings.PYTHON if getattr(sys, "frozen", False) else sys.executable],
    ".ps1": ["powershell", "-NoProfile", "-File"],
    ".bat": ["cmd", "/c"],
    ".cmd": ["cmd", "/c"],
    }

    def __init__(self):
        self.path = settings.MACRO_PATH
        self.run_manager = get_run_manager()

    def list_macros(self) -> list[MacroInfo]:
        res = []
        for file in self.path.rglob("*"):
            if file.is_file():
                rel = file.relative_to(self.path)
                if any(part.startswith("_") for part in rel.parts):
                    continue
                folder = rel.parent.as_posix()
                args, desc = self._get_args_desc(file)
                res.append(MacroInfo(
                    id=rel.as_posix(),
                    folder="" if folder == "." else folder,
                    name=file.stem,
                    args=args,
                    description=desc,
                    )
                )
        return sorted(res, key=lambda m: (m.folder, m.name))

    def _get_args_desc(self, file: Path) -> tuple[list[MacroArg], str | None]:
        lines = []
        if file.suffix == ".py":
            source = file.read_text(encoding="utf-8-sig", errors="replace")
            lines = (ast.get_docstring(ast.parse(source)) or "").splitlines()
        else:
            with file.open(encoding="utf-8-sig", errors="replace") as f:
                for line in f:
                    line = line.strip()
                    for prefix in ("#", "::", "REM "):
                        if line.upper().startswith(prefix):
                            lines.append(line[len(prefix):].strip())
                            break
                    else:
                        break

        args = []
        if lines and lines[0].lower().startswith("args:"):
            signature = lines.pop(0)[len("args:"):]
            for item in signature.split(","):
                if item.strip():
                    name, _, type_ = item.partition(":")
                    args.append(MacroArg(name=name.strip(), type=type_.strip()))

        return args, "\n".join(lines) or None

    async def execute_macro(self, request: RunRequest) -> Run:
        macro = next((m for m in self.list_macros() if m.id == request.macro_id), None)
        if macro is None:
            raise MacroNotFound(request.macro_id)
        path = self.path / macro.id
        values = self._validate_args(macro, request.args)
        cmd = [*self.INTERPRETERS.get(path.suffix.lower(), []), str(path), *values]
        return await self.run_manager.start(macro.id, cmd, path.parent)

    def _validate_args(self, macro: MacroInfo, args: dict[str, str]) -> list[str]:
        extra = set(args) - {a.name for a in macro.args}
        if extra:
            raise InvalidMacroArgs(f"unexpected args: {', '.join(sorted(extra))}")

        values = []
        for arg in macro.args:
            if arg.name not in args:
                raise InvalidMacroArgs(f'missing arg "{arg.name}"')
            value = args[arg.name]
            try:
                if arg.type == "int":
                    value = str(int(value))
                elif arg.type == "float":
                    value = str(float(value))
                elif arg.type == "bool":
                    value = value.lower()
                    if value not in ("true", "false"):
                        raise ValueError
            except ValueError:
                raise InvalidMacroArgs(
                    f'arg "{arg.name}" must be {arg.type}, got "{args[arg.name]}"'
                ) from None
            if macro.id.lower().endswith((".bat", ".cmd")) and any(c in value for c in '&|<>^%"!\r\n'):
                raise InvalidMacroArgs(f'arg "{arg.name}" contains forbidden characters')
            values.append(value)
        return values

    