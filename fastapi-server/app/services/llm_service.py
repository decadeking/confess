"""DeepSeek-V4 LLM service (OpenAI-compatible API)."""

import os
from openai import OpenAI

_client: OpenAI | None = None

_EMBEDDING_MODEL = os.getenv("EMBEDDING_MODEL", "text-embedding-3-small")
_CHAT_MODEL = os.getenv("DEEPSEEK_MODEL", "deepseek-v4-flash")


def get_client() -> OpenAI:
    global _client
    if _client is None:
        _client = OpenAI(
            api_key=os.getenv("DEEPSEEK_API_KEY", "你的密钥"),
            base_url=os.getenv("DEEPSEEK_BASE_URL", "https://api.deepseek.com"),
        )
    return _client


def get_embedding(text: str) -> list[float]:
    """Generate embedding vector for a text."""
    client = get_client()
    resp = client.embeddings.create(
        model=_EMBEDDING_MODEL,
        input=text[:8000],  # truncate for embedding API
    )
    return resp.data[0].embedding


def chat_with_context(query: str, context_chunks: list[dict],
                      history: list[dict] | None = None) -> str:
    """LLM chat with RAG context injection."""

    context_text = "\n\n".join(
        f"[来源 {i+1}] {chunk['content']}"
        for i, chunk in enumerate(context_chunks)
    )

    system_prompt = (
        "你是小意，一个个人学习知识库智能助手。"
        "请基于以下提供的学习资料回答用户问题。"
        "如果资料中不包含相关信息，请如实告知用户，不要编造。"
        "回答时请引用来源编号。\n\n"
        f"## 参考资料\n{context_text}"
    )

    messages = [{"role": "system", "content": system_prompt}]
    if history:
        messages.extend(history)
    messages.append({"role": "user", "content": query})

    client = get_client()
    resp = client.chat.completions.create(
        model=_CHAT_MODEL,
        messages=messages,
        max_tokens=int(os.getenv("RAG_MAX_TOKENS", "2048")),
        temperature=0.3,
    )

    return resp.choices[0].message.content or ""


def chunk_text(text: str, chunk_size: int = 512, overlap: int = 64) -> list[str]:
    """Simple overlapping text chunking."""
    chunks = []
    start = 0
    while start < len(text):
        end = start + chunk_size
        chunks.append(text[start:end])
        start = end - overlap
    return chunks
