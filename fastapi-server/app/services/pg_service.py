"""PostgreSQL + pgvector service for RAG retrieval.

使用 psycopg2 连接池保证并发安全（FastAPI 异步多请求场景下
单连接会被污染，必须用连接池或每请求新建连接）。
"""

import os
import psycopg2
import psycopg2.extras
import psycopg2.pool
import json

_pool: psycopg2.pool.ThreadedConnectionPool | None = None


def init_pg():
    """初始化连接池。"""
    global _pool
    if _pool is not None:
        return
    _pool = psycopg2.pool.ThreadedConnectionPool(
        minconn=int(os.getenv("PG_POOL_MIN", "2")),
        maxconn=int(os.getenv("PG_POOL_MAX", "10")),
        host=os.getenv("PG_HOST", "localhost"),
        port=os.getenv("PG_PORT", "5432"),
        dbname=os.getenv("PG_DB", "xiaoyi_online"),
        user=os.getenv("PG_USER", "postgres"),
        password=os.getenv("PG_PASSWORD", ""),
    )
    print("[PG] Connection pool initialized")


def _get_conn():
    """从池中获取连接。"""
    if _pool is None:
        init_pg()
    return _pool.getconn() if _pool else None


def _put_conn(conn):
    """归还连接。"""
    if _pool and conn:
        _pool.putconn(conn)


def search_similar(embedding: list[float], user_id: int, top_k: int = 5) -> list[dict]:
    """pgvector cosine similarity search on document_chunks。"""
    conn = _get_conn()
    if conn is None:
        return []
    try:
        vec_str = "[" + ",".join(str(v) for v in embedding) + "]"
        sql = """
            SELECT dc.id, dc.document_id, dc.content, dc.metadata,
                   1 - (dc.embedding <=> %s::vector) AS similarity
            FROM document_chunks dc
            WHERE dc.user_id = %s
            ORDER BY dc.embedding <=> %s::vector
            LIMIT %s
        """
        with conn.cursor(cursor_factory=psycopg2.extras.RealDictCursor) as cur:
            cur.execute(sql, (vec_str, user_id, vec_str, top_k))
            return cur.fetchall()
    except Exception as e:
        print(f"[PG] search_similar failed: {e}")
        return []
    finally:
        _put_conn(conn)


def insert_chunk(user_id: int, document_id: int, chunk_index: int,
                 content: str, embedding: list[float], metadata: dict = None) -> int:
    """Insert a document chunk with its embedding. Returns chunk id."""
    conn = _get_conn()
    if conn is None:
        return 0
    try:
        vec_str = "[" + ",".join(str(v) for v in embedding) + "]"
        meta_json = json.dumps(metadata or {}, ensure_ascii=False)
        sql = """
            INSERT INTO document_chunks (user_id, document_id, chunk_index, content, embedding, metadata)
            VALUES (%s, %s, %s, %s, %s::vector, %s::jsonb)
            RETURNING id
        """
        with conn.cursor() as cur:
            cur.execute(sql, (user_id, document_id, chunk_index, content, vec_str, meta_json))
            conn.commit()
            row = cur.fetchone()
            return row[0] if row else 0
    except Exception as e:
        print(f"[PG] insert_chunk failed: {e}")
        conn.rollback()
        return 0
    finally:
        _put_conn(conn)


def upsert_document_online(user_id: int, document_id: int, title: str, total_chunks: int):
    """更新/插入 documents_online 主记录。"""
    conn = _get_conn()
    if conn is None:
        return
    try:
        sql = """
            INSERT INTO documents_online (mysql_doc_id, user_id, title, total_chunks)
            VALUES (%s, %s, %s, %s)
            ON CONFLICT (mysql_doc_id) DO UPDATE
            SET title = EXCLUDED.title, total_chunks = EXCLUDED.total_chunks
        """
        with conn.cursor() as cur:
            cur.execute(sql, (document_id, user_id, title, total_chunks))
            conn.commit()
    except Exception as e:
        print(f"[PG] upsert_document_online failed: {e}")
        conn.rollback()
    finally:
        _put_conn(conn)


def delete_document_chunks(user_id: int, document_id: int):
    """删除某文档的所有向量分片。"""
    conn = _get_conn()
    if conn is None:
        return
    try:
        with conn.cursor() as cur:
            cur.execute(
                "DELETE FROM document_chunks WHERE user_id = %s AND document_id = %s",
                (user_id, document_id),
            )
            conn.commit()
    except Exception as e:
        print(f"[PG] delete_document_chunks failed: {e}")
        conn.rollback()
    finally:
        _put_conn(conn)


def list_documents_online(user_id: int) -> list[dict]:
    """列出用户的向量库文档主记录。"""
    conn = _get_conn()
    if conn is None:
        return []
    try:
        sql = """
            SELECT mysql_doc_id AS document_id, title, total_chunks, created_at
            FROM documents_online
            WHERE user_id = %s
            ORDER BY created_at DESC
        """
        with conn.cursor(cursor_factory=psycopg2.extras.RealDictCursor) as cur:
            cur.execute(sql, (user_id,))
            return cur.fetchall()
    except Exception as e:
        print(f"[PG] list_documents_online failed: {e}")
        return []
    finally:
        _put_conn(conn)
