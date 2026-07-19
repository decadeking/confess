"""Redis cache service."""

import os
import redis
import json

_redis_client: redis.Redis | None = None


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
