"""XiaoYi FastAPI - LLM Inference + RAG Pipeline + Document Processing."""

import os
from contextlib import asynccontextmanager
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from dotenv import load_dotenv

load_dotenv()


@asynccontextmanager
async def lifespan(_app: FastAPI):
    """Startup/shutdown lifecycle."""
    from app.services.pg_service import init_pg
    from app.services.redis_service import init_redis
    init_pg()
    init_redis()
    yield

app = FastAPI(
    title="XiaoYi LLM Service",
    version="0.2.0",
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

from app.api.chat import router as chat_router
from app.api.documents import router as docs_router
from app.api.settings import router as settings_router

app.include_router(chat_router, prefix="/api")
app.include_router(docs_router, prefix="/api")
app.include_router(settings_router, prefix="/api")

@app.get("/health")
async def health():
    return {"status": "UP", "service": "xiaoyi-fastapi"}
