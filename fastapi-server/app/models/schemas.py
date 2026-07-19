"""Pydantic models for FastAPI."""

from pydantic import BaseModel, Field
from typing import Optional, List


class ChatRequest(BaseModel):
    user_id: int
    session_id: str
    content: str
    history: Optional[List[dict]] = None
    # 是否强制走 RAG（默认 False 由系统判定）
    force_rag: Optional[bool] = False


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
    is_rag: bool = False
    sources: List[SourceRef] = []


class ApiResponse(BaseModel):
    code: int = 200
    message: str = "success"
    data: Optional[dict] = None


class EmbedNoteRequest(BaseModel):
    """笔记向量化入库请求"""
    user_id: int
    document_id: int = Field(description="MySQL 中的 documents/notes 主键")
    title: str
    content: str
    category: str = "note"
    tags: str = ""


class EmbedDocumentRequest(BaseModel):
    """通用文档向量化入库请求"""
    user_id: int
    document_id: int
    title: str
    content: str
    category: str = "document"
    tags: str = ""


class EmbedResponse(BaseModel):
    success: bool
    chunks: int = 0
    document_id: int


class HistoryItem(BaseModel):
    role: str
    content: str
