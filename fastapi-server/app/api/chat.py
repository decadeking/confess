"""Chat API endpoint - RAG retrieval + LLM inference."""

import time
import uuid
from fastapi import APIRouter
from app.models.schemas import ChatRequest, ChatResponse, ApiResponse, SourceRef
from app.services.llm_service import get_embedding, chat_with_context
from app.services.pg_service import search_similar
from app.services.redis_service import cache_get, cache_set

router = APIRouter()


@router.post("/chat")
async def chat(req: ChatRequest):
    # 1. Check Redis cache
    cache_key = f"chat:{req.user_id}:{req.session_id}:{req.content[:50]}"
    cached = cache_get(cache_key)
    if cached:
        return ApiResponse(data=cached)

    # 2. Generate embedding for user query
    embedding = get_embedding(req.content)

    # 3. pgvector semantic search
    chunks = search_similar(embedding, req.user_id, top_k=5)

    sources = [
        SourceRef(
            doc_id=str(chunk.get("document_id", "")),
            title=chunk.get("metadata", {}).get("title", ""),
            snippet=(chunk.get("content", "") or "")[:200],
            score=round(float(chunk.get("similarity", 0)), 4),
        )
        for chunk in chunks
    ]

    # 4. LLM inference with RAG context
    context_chunks = [
        {"content": chunk["content"]}
        for chunk in chunks
    ] if chunks else []

    llm_answer = chat_with_context(
        query=req.content,
        context_chunks=context_chunks,
        history=req.history,
    )

    # 5. Build response
    msg_id = uuid.uuid4().hex[:12]
    response_data = {
        "message": {
            "id": msg_id,
            "role": "assistant",
            "content": llm_answer,
            "timestamp": int(time.time() * 1000),
            "mode": "online",
            "sources": [s.model_dump() for s in sources],
        }
    }

    # 6. Cache response
    cache_set(cache_key, response_data, ttl=600)

    return ApiResponse(data=response_data)
