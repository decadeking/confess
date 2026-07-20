"""Document processing API - 分块 + 向量化 + 入库（异步）+ 状态回调 SpringBoot。"""

import os
import json
import urllib.request
from fastapi import APIRouter
from app.models.schemas import (
    EmbedNoteRequest,
    EmbedDocumentRequest,
    EmbedResponse,
    ApiResponse,
)
from app.services.llm_service import get_embedding, chunk_text
from app.services.pg_service import (
    insert_chunk,
    upsert_document_online,
    delete_document_chunks,
    list_documents_online,
)

router = APIRouter()

# SpringBoot 回调地址（容器内通信走 http://backend:8080 或 http://localhost:8080）
_SPRINGBOOT_BASE_URL = os.getenv("SPRINGBOOT_BASE_URL", "http://localhost:8080")


def _notify_vectorized(document_id: int, status: int, chunk_count: int):
    """异步通知 SpringBot 更新 documents.vectorized 状态。

    status: 1=成功 2=失败
    失败不阻塞主流程，只打日志。
    """
    try:
        url = f"{_SPRINGBOOT_BASE_URL}/api/documents/{document_id}/vectorized"
        payload = json.dumps({
            "status": status,
            "chunk_count": chunk_count,
        }).encode("utf-8")
        req = urllib.request.Request(
            url,
            data=payload,
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        with urllib.request.urlopen(req, timeout=5) as resp:
            body = resp.read().decode("utf-8", errors="ignore")
            print(f"[Embed] vectorized callback doc_id={document_id} status={status} resp={body[:200]}")
    except Exception as e:
        print(f"[Embed] vectorized callback failed doc_id={document_id}: {e}")


@router.post("/documents/embed", response_model=ApiResponse)
async def embed_document(req: EmbedDocumentRequest):
    """通用文档向量化入库：分块 → embedding → 写入 pgvector → 回调状态。"""
    try:
        chunks = chunk_text(req.content)
        if not chunks:
            _notify_vectorized(req.document_id, status=2, chunk_count=0)
            return ApiResponse(code=400, message="文档内容为空", data=None)

        # 先清空旧分片（支持重复入库更新）
        delete_document_chunks(req.user_id, req.document_id)

        metadata_base = {
            "title": req.title,
            "category": req.category,
            "tags": req.tags,
            "source": "document",
        }

        count = 0
        for idx, chunk in enumerate(chunks):
            try:
                emb = await get_embedding(chunk, user_id=req.user_id)
                insert_chunk(
                    user_id=req.user_id,
                    document_id=req.document_id,
                    chunk_index=idx,
                    content=chunk,
                    embedding=emb,
                    metadata=metadata_base,
                )
                count += 1
            except Exception as e:
                print(f"[Embed] chunk {idx} failed: {e}")

        upsert_document_online(req.user_id, req.document_id, req.title, count)

        # 向 SpringBoot 回调最终状态：count>0 视为成功
        _notify_vectorized(req.document_id, status=1 if count > 0 else 2, chunk_count=count)

        return ApiResponse(data=EmbedResponse(
            success=count > 0,
            chunks=count,
            document_id=req.document_id,
        ).model_dump())
    except Exception as e:
        _notify_vectorized(req.document_id, status=2, chunk_count=0)
        return ApiResponse(code=500, message=f"向量化失败: {e}", data=None)


@router.post("/notes/embed", response_model=ApiResponse)
async def embed_note(req: EmbedNoteRequest):
    """笔记向量化入库（与文档共用 document_chunks 表，document_id 用 notes.id）。"""
    try:
        # 把 title 拼到 content 前面一起分块，确保标题语义也能被检索到
        # 否则 title 里的关键信息（如"雷霆所击，无不泯灭"）不会进向量库
        full_text = (req.title + "\n\n" + req.content) if req.title else req.content
        chunks = chunk_text(full_text)
        if not chunks:
            return ApiResponse(code=400, message="笔记内容为空", data=None)

        # 笔记 id 作为 document_id；先清空旧分片
        delete_document_chunks(req.user_id, req.document_id)

        metadata_base = {
            "title": req.title,
            "category": req.category,
            "tags": req.tags,
            "source": "note",
        }

        count = 0
        for idx, chunk in enumerate(chunks):
            try:
                emb = await get_embedding(chunk, user_id=req.user_id)
                insert_chunk(
                    user_id=req.user_id,
                    document_id=req.document_id,
                    chunk_index=idx,
                    content=chunk,
                    embedding=emb,
                    metadata=metadata_base,
                )
                count += 1
            except Exception as e:
                print(f"[Embed Note] chunk {idx} failed: {e}")

        upsert_document_online(req.user_id, req.document_id, req.title, count)

        # 笔记不回调 SpringBoot（notes 表无 vectorized 字段）
        return ApiResponse(data=EmbedResponse(
            success=count > 0,
            chunks=count,
            document_id=req.document_id,
        ).model_dump())
    except Exception as e:
        return ApiResponse(code=500, message=f"笔记向量化失败: {e}", data=None)


@router.delete("/documents/{user_id}/{document_id}/embeddings", response_model=ApiResponse)
async def delete_embeddings(user_id: int, document_id: int):
    """删除某文档/笔记在向量库的所有分片。"""
    delete_document_chunks(user_id, document_id)
    return ApiResponse(data={"deleted": True, "document_id": document_id})


@router.get("/documents/{user_id}/embeddings", response_model=ApiResponse)
async def list_embeddings(user_id: int):
    """列出用户在向量库的文档主记录。"""
    docs = list_documents_online(user_id)
    return ApiResponse(data={"items": [dict(d) for d in docs]})
