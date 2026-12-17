import os
from pathlib import Path

from dotenv import load_dotenv

PROJECT_ROOT = Path(__file__).resolve().parents[3]
load_dotenv(PROJECT_ROOT / ".env")


class settings:
    MACRO_PATH = Path(os.environ.get("MACRO_PATH", PROJECT_ROOT / "macros")).resolve()
    TOKEN = os.environ["MACRO_TOKEN"]
