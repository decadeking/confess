"""Pydantic models for FastAPI."""

from pydantic import BaseModel
from typing import Optional


class ChatRequest(BaseModel):
    user_id: int
    session_id: str
    content: str
    history: Optional[list[dict]] = None


class SourceRef(BaseModel):
    doc_id: str = ""
    title: str = ""
    snippet: str = ""
    score: float = 0.0


class ChatResponse(BaseModel):
    id: str
    role: str = "assistant"
    content: str
    timestamp: int
    mode: str = "online"
    sources: list[SourceRef] = []


class ApiResponse(BaseModel):
    code: int = 200
    message: str = "success"
    data: dict | None = None
