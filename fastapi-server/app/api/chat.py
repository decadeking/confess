"""Chat API endpoint - 普通/RAG 判定 + 短期记忆 + SSE 流式输出（异步）。"""

import time
import uuid
import json
from fastapi import APIRouter
from fastapi.responses import StreamingResponse
from app.models.schemas import ChatRequest, ApiResponse, SourceRef
from app.services.llm_service import (
    get_embedding,
    should_use_rag,
    chat_plain,
    chat_plain_stream,
    chat_with_context,
    chat_with_context_stream,
)
from app.services.pg_service import search_similar
from app.services.redis_service import (
    cache_get,
    cache_set,
    get_history,
    append_history,
)

router = APIRouter()


def _extract_title(metadata) -> str:
    """从 metadata 提取 title（兼容 dict / str / None）。"""
    if isinstance(metadata, dict):
        return metadata.get("title", "") or ""
    return ""


@router.post("/chat")
async def chat(req: ChatRequest):
    """同步对话接口（保留兼容；前端默认走流式 /chat/stream）。"""
    # 1. 合并短期记忆 + 入参 history
    redis_history = get_history(req.user_id, req.session_id)
    history = (req.history or []) + redis_history
    history = history[-20:]

    # 2. 普通/RAG 判定
    use_rag = should_use_rag(req.content, req.force_rag or False)

    # 3. 写入用户消息到短期记忆
    append_history(req.user_id, req.session_id, "user", req.content)

    sources: list[SourceRef] = []
    context_chunks: list[dict] = []

    if use_rag:
        try:
            embedding = await get_embedding(req.content, user_id=req.user_id)
            chunks = search_similar(embedding, req.user_id, top_k=5)
            sources = [
                SourceRef(
                    doc_id=str(chunk.get("document_id", "")),
                    title=_extract_title(chunk.get("metadata")),
                    snippet=(chunk.get("content", "") or "")[:200],
                    score=round(float(chunk.get("similarity", 0)), 4),
                )
                for chunk in chunks
            ]
            context_chunks = [{"content": c["content"]} for c in chunks] if chunks else []
        except Exception as e:
            print(f"[Chat] RAG retrieval failed, fallback to plain: {e}")
            use_rag = False

    # 4. LLM 推理
    if use_rag and context_chunks:
        ai_answer = await chat_with_context(req.content, context_chunks, history, user_id=req.user_id)
    else:
        ai_answer = await chat_plain(req.content, history, user_id=req.user_id)

    # 5. 写入 AI 回复到短期记忆
    append_history(req.user_id, req.session_id, "assistant", ai_answer)

    msg_id = uuid.uuid4().hex[:12]
    response_data = {
        "message": {
            "id": msg_id,
            "role": "assistant",
            "content": ai_answer,
            "timestamp": int(time.time() * 1000),
            "mode": "online",
            "is_rag": use_rag,
            "sources": [s.model_dump() for s in sources],
        }
    }

    cache_key = f"chat:{req.user_id}:{req.session_id}:{req.content[:50]}"
    cache_set(cache_key, response_data, ttl=600)

    return ApiResponse(data=response_data)


@router.post("/chat/stream")
async def chat_stream(req: ChatRequest):
    """SSE 流式对话接口。

    事件格式：
    - event: meta      data: {"is_rag": bool, "sources": [...]}
    - event: delta     data: {"content": "..."}
    - event: done      data: {"id": "...", "timestamp": ..., "is_rag": bool, "mode": "online"}
    - event: error     data: {"message": "..."}
    """
    async def event_generator():
        try:
            # 1. 短期记忆
            redis_history = get_history(req.user_id, req.session_id)
            history = (req.history or []) + redis_history
            history = history[-20:]

            # 2. 判定
            use_rag = should_use_rag(req.content, req.force_rag or False)

            # 3. 写入用户消息
            append_history(req.user_id, req.session_id, "user", req.content)

            sources: list[SourceRef] = []
            context_chunks: list[dict] = []

            if use_rag:
                try:
                    embedding = await get_embedding(req.content, user_id=req.user_id)
                    chunks = search_similar(embedding, req.user_id, top_k=5)
                    sources = [
                        SourceRef(
                            doc_id=str(chunk.get("document_id", "")),
                            title=_extract_title(chunk.get("metadata")),
                            snippet=(chunk.get("content", "") or "")[:200],
                            score=round(float(chunk.get("similarity", 0)), 4),
                        )
                        for chunk in chunks
                    ]
                    context_chunks = [{"content": c["content"]} for c in chunks] if chunks else []
                except Exception as e:
                    print(f"[Chat Stream] RAG retrieval failed: {e}")
                    use_rag = False

            # 4. 推送 meta 事件
            meta_payload = {
                "is_rag": use_rag,
                "sources": [s.model_dump() for s in sources],
            }
            yield f"event: meta\ndata: {json.dumps(meta_payload, ensure_ascii=False)}\n\n"

            # 5. 流式推理（async yield，不阻塞事件循环）
            full_answer: list[str] = []
            try:
                if use_rag and context_chunks:
                    stream = chat_with_context_stream(req.content, context_chunks, history, user_id=req.user_id)
                else:
                    stream = chat_plain_stream(req.content, history, user_id=req.user_id)

                async for token in stream:
                    full_answer.append(token)
                    delta_payload = {"content": token}
                    yield f"event: delta\ndata: {json.dumps(delta_payload, ensure_ascii=False)}\n\n"
            except Exception as e:
                err_payload = {"message": f"LLM 推理失败: {e}"}
                yield f"event: error\ndata: {json.dumps(err_payload, ensure_ascii=False)}\n\n"
                return

            answer_text = "".join(full_answer)

            # 6. 写入短期记忆
            append_history(req.user_id, req.session_id, "assistant", answer_text)

            # 7. done 事件
            done_payload = {
                "id": uuid.uuid4().hex[:12],
                "timestamp": int(time.time() * 1000),
                "is_rag": use_rag,
                "mode": "online",
            }
            yield f"event: done\ndata: {json.dumps(done_payload, ensure_ascii=False)}\n\n"

        except Exception as e:
            err_payload = {"message": f"服务异常: {e}"}
            yield f"event: error\ndata: {json.dumps(err_payload, ensure_ascii=False)}\n\n"

    return StreamingResponse(
        event_generator(),
        media_type="text/event-stream",
        headers={
            "Cache-Control": "no-cache",
            "X-Accel-Buffering": "no",
            "Connection": "keep-alive",
        },
    )
