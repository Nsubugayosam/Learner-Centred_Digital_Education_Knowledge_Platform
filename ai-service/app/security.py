"""Bearer-token validation mirroring every other service's JwtDecoderFactory/
JwtAuthenticationConverterFactory pattern: same shared HS512 secret, same "authorities"/"roles"
claim shape. Independent of the Gateway's own AuthenticationFilter check (defense in depth)."""
from dataclasses import dataclass, field

import jwt
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from app.config import JWT_SECRET

_bearer = HTTPBearer(auto_error=False)


@dataclass(frozen=True)
class Identity:
    user_id: str | None
    authorities: list[str] = field(default_factory=list)
    roles: list[str] = field(default_factory=list)

    def has_authority(self, authority: str) -> bool:
        return authority in self.authorities


def current_identity(
    credentials: HTTPAuthorizationCredentials | None = Depends(_bearer),
) -> Identity:
    if credentials is None:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Authentication is required.")
    try:
        claims = jwt.decode(credentials.credentials, JWT_SECRET, algorithms=["HS512"])
    except jwt.PyJWTError:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "The access token is invalid.")
    authorities = [item for item in claims.get("authorities") or [] if isinstance(item, str)]
    roles = [item for item in claims.get("roles") or [] if isinstance(item, str)]
    return Identity(user_id=claims.get("userId"), authorities=authorities, roles=roles)


def require_authority(authority: str):
    """Dependency factory mirroring the Java services' `.hasAuthority(...)` route gate."""

    def check(identity: Identity = Depends(current_identity)) -> Identity:
        if not identity.has_authority(authority):
            raise HTTPException(status.HTTP_403_FORBIDDEN, "This action requires " + authority)
        return identity

    return check
