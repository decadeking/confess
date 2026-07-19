"""DeepSeek LLM service (OpenAI-compatible API) - 异步版。

- 普通聊天直接调用 LLM，不走 RAG
- 专业知识/英语学习类问题走 RAG 语义检索 + 上下文注入
- 使用 AsyncOpenAI 不阻塞 FastAPI 事件循环
- 支持用户级 API Key / 模型 / temperature（通过 get_user_setting）
"""

import os
import re
from openai import AsyncOpenAI

# 全局默认客户端（未配置用户级设置时使用）
_default_client: AsyncOpenAI | None = None

_DEFAULT_EMBEDDING_MODEL = "text-embedding-3-small"
_DEFAULT_CHAT_MODEL = "deepseek-chat"
_DEFAULT_BASE_URL = "https://api.deepseek.com"

# 触发 RAG 的关键词
_RAG_KEYWORDS = [
    "笔记", "知识库", "文档", "资料", "学习资料", "查找", "检索", "搜一下", "参考",
    "之前记", "我记过", "我学过", "我记得",
    "英语", "english", "单词", "语法", "翻译", "translate", "例句", "发音",
    "听力", "口语", "阅读理解", "写作", "作文", "词汇", "phrase", "idiom",
    "专业", "课程", "教材", "原理", "定义", "概念", "解释一下", "详细说明",
    "总结", "归纳", "考点", "知识点", "公式", "算法", "代码",
    "rag", "向量", "embedding",
]

_CHAT_KEYWORDS = [
    "你好", "您好", "hi", "hello", "hey", "早上好", "下午好", "晚上好",
    "谢谢", "感谢", "thanks", "再见", "bye", "晚安",
    "你是谁", "你叫什么", "你叫啥", "你是啥", "你能做什么", "帮助",
    "在吗", "在不在", "??",
]


def _get_default_client() -> AsyncOpenAI:
    """获取全局默认 AsyncOpenAI 客户端。"""
    global _default_client
    if _default_client is None:
        _default_client = AsyncOpenAI(
            api_key=os.getenv("DEEPSEEK_API_KEY", "你的密钥"),
            base_url=os.getenv("DEEPSEEK_BASE_URL", _DEFAULT_BASE_URL),
        )
    return _default_client


def _get_user_client(user_id: int | None) -> tuple[AsyncOpenAI, str, str, float]:
    """获取用户级客户端和配置。返回 (client, chat_model, embedding_model, temperature)。

    若用户未自定义设置，返回全局默认客户端。
    """
    # 延迟导入避免循环依赖
    try:
        from app.api.settings import get_user_setting
        user_cfg = get_user_setting(user_id) if user_id else None
    except Exception:
        user_cfg = None

    if user_cfg:
        api_key = user_cfg.get("llm_api_key") or os.getenv("DEEPSEEK_API_KEY", "")
        base_url = user_cfg.get("llm_base_url") or os.getenv("DEEPSEEK_BASE_URL", _DEFAULT_BASE_URL)
        client = AsyncOpenAI(api_key=api_key, base_url=base_url)
        return (
            client,
            user_cfg.get("chat_model") or os.getenv("DEEPSEEK_MODEL", _DEFAULT_CHAT_MODEL),
            user_cfg.get("embedding_model") or os.getenv("EMBEDDING_MODEL", _DEFAULT_EMBEDDING_MODEL),
            float(user_cfg.get("temperature", 0.3)),
        )

    return (
        _get_default_client(),
        os.getenv("DEEPSEEK_MODEL", _DEFAULT_CHAT_MODEL),
        os.getenv("EMBEDDING_MODEL", _DEFAULT_EMBEDDING_MODEL),
        0.3,
    )


async def get_embedding(text: str, user_id: int | None = None) -> list[float]:
    """生成文本 embedding。"""
    client, _, embedding_model, _ = _get_user_client(user_id)
    resp = await client.embeddings.create(
        model=embedding_model,
        input=text[:8000],
    )
    return resp.data[0].embedding


def _extract_msg_content(message) -> str:
    """从 OpenAI 响应 message 中提取内容，兼容推理模型。

    推理模型（如 deepseek-v4-pro / deepseek-reasoner）的最终回答在 message.content，
    思考过程在 message.reasoning_content。如果 content 为空，回退到 reasoning_content。
    """
    content = getattr(message, "content", None) or ""
    if content:
        return content
    # 推理模型可能只返回 reasoning_content
    reasoning = getattr(message, "reasoning_content", None) or ""
    return reasoning


def _extract_delta_content(delta) -> str:
    """从流式 delta 中提取内容，兼容推理模型。

    优先返回 content；若 content 为空则返回 reasoning_content。
    """
    content = getattr(delta, "content", None) or ""
    if content:
        return content
    reasoning = getattr(delta, "reasoning_content", None) or ""
    return reasoning


def should_use_rag(query: str, force_rag: bool = False) -> bool:
    """判定是否需要走 RAG。"""
    if force_rag:
        return True

    q = query.lower().strip()
    if not q:
        return False

    if any(kw in q for kw in _RAG_KEYWORDS):
        return True

    if any(kw in q for kw in _CHAT_KEYWORDS):
        return False

    if len(query) > 12 or ("?" in query) or ("？" in query):
        return True

    return False


async def chat_plain(query: str, history: list[dict] | None = None,
                     user_id: int | None = None) -> str:
    """普通聊天：直接调 LLM，不注入 RAG 上下文。"""
    client, chat_model, _, temperature = _get_user_client(user_id)

    system_prompt = (
        "你是小意，一个温暖友好的个人学习知识库助手。"
        "现在用户和你闲聊，请自然地回应。"
        "如果用户的问题涉及专业知识、英语学习、笔记检索等，"
        "可以提示用户使用更具体的关键词以启用知识库检索。"
    )

    messages = [{"role": "system", "content": system_prompt}]
    if history:
        messages.extend(history[-10:])
    messages.append({"role": "user", "content": query})

    resp = await client.chat.completions.create(
        model=chat_model,
        messages=messages,
        max_tokens=int(os.getenv("PLAIN_MAX_TOKENS", "2048")),
        temperature=0.7,
    )
    return _extract_msg_content(resp.choices[0].message)


async def chat_plain_stream(query: str, history: list[dict] | None = None,
                            user_id: int | None = None):
    """普通聊天流式输出，async yield 每个 token。

    兼容推理模型（deepseek-v4-pro / deepseek-reasoner）：
    优先返回 delta.content，若为空则返回 delta.reasoning_content。
    """
    client, chat_model, _, _ = _get_user_client(user_id)

    system_prompt = (
        "你是小意，一个温暖友好的个人学习知识库助手。"
        "现在用户和你闲聊，请自然地回应。"
        "如果用户的问题涉及专业知识、英语学习、笔记检索等，"
        "可以提示用户使用更具体的关键词以启用知识库检索。"
    )

    messages = [{"role": "system", "content": system_prompt}]
    if history:
        messages.extend(history[-10:])
    messages.append({"role": "user", "content": query})

    stream = await client.chat.completions.create(
        model=chat_model,
        messages=messages,
        max_tokens=int(os.getenv("PLAIN_MAX_TOKENS", "2048")),
        temperature=0.7,
        stream=True,
    )
    async for chunk in stream:
        if chunk.choices:
            token = _extract_delta_content(chunk.choices[0].delta)
            if token:
                yield token


async def chat_with_context(query: str, context_chunks: list[dict],
                            history: list[dict] | None = None,
                            user_id: int | None = None) -> str:
    """RAG 模式同步推理。"""
    client, chat_model, _, temperature = _get_user_client(user_id)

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
        messages.extend(history[-10:])
    messages.append({"role": "user", "content": query})

    resp = await client.chat.completions.create(
        model=chat_model,
        messages=messages,
        max_tokens=int(os.getenv("RAG_MAX_TOKENS", "4096")),
        temperature=temperature,
    )
    return _extract_msg_content(resp.choices[0].message)


async def chat_with_context_stream(query: str, context_chunks: list[dict],
                                   history: list[dict] | None = None,
                                   user_id: int | None = None):
    """RAG 模式流式输出。"""
    client, chat_model, _, temperature = _get_user_client(user_id)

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
        messages.extend(history[-10:])
    messages.append({"role": "user", "content": query})

    stream = await client.chat.completions.create(
        model=chat_model,
        messages=messages,
        max_tokens=int(os.getenv("RAG_MAX_TOKENS", "4096")),
        temperature=temperature,
        stream=True,
    )
    async for chunk in stream:
        if chunk.choices:
            token = _extract_delta_content(chunk.choices[0].delta)
            if token:
                yield token


def chunk_text(text: str, chunk_size: int = 512, overlap: int = 64) -> list[str]:
    """简单的重叠分块器：优先按段落，过长按字符切。"""
    if not text:
        return []

    paragraphs = re.split(r"\n\s*\n", text.strip())
    chunks: list[str] = []
    buf = ""

    for para in paragraphs:
        para = para.strip()
        if not para:
            continue
        if len(buf) + len(para) + 2 <= chunk_size:
            buf = (buf + "\n\n" + para) if buf else para
        else:
            if buf:
                chunks.append(buf)
            if len(para) > chunk_size:
                start = 0
                while start < len(para):
                    end = start + chunk_size
                    chunks.append(para[start:end])
                    start = end - overlap
            else:
                buf = para

    if buf:
        chunks.append(buf)

    return chunks or [text[:chunk_size]]
