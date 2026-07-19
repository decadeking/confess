"""Settings reload API - 接收 Spring Boot 推送的用户设置更新。

缓存到内存供 llm_service 读取（用户级 API Key / 模型 / temperature）。
"""

import os
from fastapi import APIRouter
from app.models.schemas import ApiResponse

router = APIRouter()

# 内存缓存每个用户的设置（生产环境建议持久化到 Redis）
_user_settings: dict[int, dict] = {}


@router.post("/settings/reload", response_model=ApiResponse)
async def reload_settings(payload: dict):
    """Spring Boot 推送用户设置；FastAPI 端缓存到内存。

    payload 字段：user_id, llm_api_key, llm_base_url, chat_model,
                  embedding_model, rag_top_k, temperature
    """
    user_id = payload.get("user_id")
    if user_id is None:
        return ApiResponse(code=400, message="user_id is required", data=None)

    _user_settings[int(user_id)] = {
        "llm_api_key": payload.get("llm_api_key", ""),
        "llm_base_url": payload.get("llm_base_url", os.getenv("DEEPSEEK_BASE_URL", "")),
        "chat_model": payload.get("chat_model", os.getenv("DEEPSEEK_MODEL", "deepseek-chat")),
        "embedding_model": payload.get("embedding_model", os.getenv("EMBEDDING_MODEL", "text-embedding-3-small")),
        "rag_top_k": int(payload.get("rag_top_k", 5)),
        "temperature": float(payload.get("temperature", 0.3)),
    }
    return ApiResponse(data={"updated": True, "user_id": user_id})


@router.get("/settings/{user_id}", response_model=ApiResponse)
async def get_settings(user_id: int):
    """查询用户当前缓存设置。"""
    s = _user_settings.get(user_id)
    if not s:
        return ApiResponse(code=404, message="未找到用户设置", data=None)
    # 脱敏
    masked = dict(s)
    if masked.get("llm_api_key"):
        k = masked["llm_api_key"]
        masked["llm_api_key"] = (k[:4] + "****" + k[-4:]) if len(k) > 8 else "****"
    return ApiResponse(data=masked)


def get_user_setting(user_id: int | None) -> dict | None:
    """供 llm_service 读取用户级配置。"""
    if user_id is None:
        return None
    return _user_settings.get(int(user_id))
