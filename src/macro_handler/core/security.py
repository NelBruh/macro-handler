import secrets

from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from macro_handler.core.config import settings

bearer = HTTPBearer()


def check_token(credentials: HTTPAuthorizationCredentials = Depends(bearer)) -> None:
    if not secrets.compare_digest(credentials.credentials.encode(), settings.TOKEN.encode()):
        raise HTTPException(status_code=401, detail="Invalid token")
