import jwt
import pytest
from fastapi import HTTPException
from fastapi.security import HTTPAuthorizationCredentials

from app.config import JWT_SECRET
from app.security import current_identity, require_authority


def _token(authorities=None, roles=None, user_id="u-1") -> str:
    claims = {"userId": user_id, "authorities": authorities or [], "roles": roles or []}
    return jwt.encode(claims, JWT_SECRET, algorithm="HS512")


def _credentials(token: str) -> HTTPAuthorizationCredentials:
    return HTTPAuthorizationCredentials(scheme="Bearer", credentials=token)


def test_missing_credentials_is_unauthenticated():
    with pytest.raises(HTTPException) as excinfo:
        current_identity(credentials=None)
    assert excinfo.value.status_code == 401


def test_malformed_token_is_unauthenticated():
    with pytest.raises(HTTPException) as excinfo:
        current_identity(credentials=_credentials("not-a-real-token"))
    assert excinfo.value.status_code == 401


def test_valid_token_extracts_identity():
    identity = current_identity(credentials=_credentials(
        _token(authorities=["AI:USE"], roles=["USER"], user_id="learner-42")))
    assert identity.user_id == "learner-42"
    assert identity.has_authority("AI:USE")
    assert not identity.has_authority("AI:ADMIN")


def test_token_signed_with_a_different_secret_is_rejected():
    forged = jwt.encode({"userId": "u-1", "authorities": []}, "a-different-secret",
                         algorithm="HS512")
    with pytest.raises(HTTPException) as excinfo:
        current_identity(credentials=_credentials(forged))
    assert excinfo.value.status_code == 401


def test_require_authority_rejects_identity_without_it():
    check = require_authority("AI:ADMIN")
    identity = current_identity(credentials=_credentials(_token(authorities=["AI:USE"])))
    with pytest.raises(HTTPException) as excinfo:
        check(identity=identity)
    assert excinfo.value.status_code == 403


def test_require_authority_accepts_identity_with_it():
    check = require_authority("AI:USE")
    identity = current_identity(credentials=_credentials(_token(authorities=["AI:USE"])))
    assert check(identity=identity) is identity
