import os
import sys
from pathlib import Path

from dotenv import load_dotenv

if getattr(sys, "frozen", False):
    PROJECT_ROOT = Path(sys.executable).parent
else:
    PROJECT_ROOT = Path(__file__).resolve().parents[3]
load_dotenv(PROJECT_ROOT / ".env")


def _fatal(message: str):
    if getattr(sys, "frozen", False):
        import ctypes

        ctypes.windll.user32.MessageBoxW(0, message, "macro-handler", 0x10)
    sys.exit(message)


class settings:
    MACRO_PATH = Path(os.environ.get("MACRO_PATH", PROJECT_ROOT / "macros")).resolve()
    TOKEN = os.environ.get("MACRO_TOKEN") or _fatal(
        f"Falta MACRO_TOKEN. Crea un fichero .env en {PROJECT_ROOT} (mira .env.example)."
    )
    PYTHON = os.environ.get("MACRO_PYTHON", "python")
