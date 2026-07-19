"""Redis cache service + 短期记忆（会话上下文持久化）。"""

import os
import redis
import json

_redis_client: redis.Redis | None = None

# 会话短期记忆：保留最近 10 轮（即 20 条消息），TTL 30 分钟
_HISTORY_TTL = int(os.getenv("SESSION_HISTORY_TTL", "1800"))
_HISTORY_MAX = int(os.getenv("SESSION_HISTORY_MAX", "20"))


def get_redis() -> redis.Redis | None:
    return _redis_client


def init_redis():
    global _redis_client
    try:
        _redis_client = redis.Redis(
            host=os.getenv("REDIS_HOST", "localhost"),
            port=int(os.getenv("REDIS_PORT", "6379")),
            password=os.getenv("REDIS_PASSWORD") or None,
            decode_responses=True,
            socket_connect_timeout=3,
        )
        _redis_client.ping()
        print("[Redis] Connected")
    except Exception as e:
        print(f"[Redis] Connection failed: {e}")
        _redis_client = None


def cache_get(key: str) -> dict | None:
    r = get_redis()
    if r is None:
        return None
    try:
        val = r.get(key)
        return json.loads(val) if val else None
    except Exception:
        return None


def cache_set(key: str, value: dict, ttl: int = 3600):
    r = get_redis()
    if r is None:
        return
    try:
        r.setex(key, ttl, json.dumps(value))
    except Exception:
        pass


# ============== 短期记忆 ==============

def _history_key(user_id: int, session_id: str) -> str:
    return f"history:{user_id}:{session_id}"


def get_history(user_id: int, session_id: str) -> list[dict]:
    """获取会话短期记忆。"""
    r = get_redis()
    if r is None:
        return []
    try:
        val = r.get(_history_key(user_id, session_id))
        return json.loads(val) if val else []
    except Exception:
        return []


def append_history(user_id: int, session_id: str, role: str, content: str):
    """追加一条对话到短期记忆，自动截断保留最近 N 条。"""
    r = get_redis()
    if r is None:
        return
    try:
        history = get_history(user_id, session_id)
        history.append({"role": role, "content": content})
        # 截断保留最近 _HISTORY_MAX 条
        if len(history) > _HISTORY_MAX:
            history = history[-_HISTORY_MAX:]
        r.setex(_history_key(user_id, session_id), _HISTORY_TTL, json.dumps(history))
    except Exception as e:
        print(f"[Redis] append_history failed: {e}")


def clear_history(user_id: int, session_id: str):
    """清空指定会话的短期记忆。"""
    r = get_redis()
    if r is None:
        return
    try:
        r.delete(_history_key(user_id, session_id))
    except Exception:
        pass
