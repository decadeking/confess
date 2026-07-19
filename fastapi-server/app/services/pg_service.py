"""PostgreSQL + pgvector service for RAG retrieval."""

import os
import psycopg2
import psycopg2.extras
import json

_pg_conn = None

def get_pg():
    return _pg_conn

def init_pg():
    global _pg_conn
    _pg_conn = psycopg2.connect(
        host=os.getenv("PG_HOST", "localhost"),
        port=os.getenv("PG_PORT", "5432"),
        dbname=os.getenv("PG_DB", "xiaoyi_online"),
        user=os.getenv("PG_USER", "postgres"),
        password=os.getenv("PG_PASSWORD", ""),
    )
    _pg_conn.autocommit = True
    print("[PG] Connected to PostgreSQL")


def search_similar(embedding: list[float], user_id: int, top_k: int = 5) -> list[dict]:
    """pgvector cosine similarity search on document_chunks."""
    conn = get_pg()
    if conn is None:
        return []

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


def insert_chunk(user_id: int, document_id: int, chunk_index: int,
                 content: str, embedding: list[float], metadata: dict = None):
    """Insert a document chunk with its embedding."""
    conn = get_pg()
    if conn is None:
        return

    vec_str = "[" + ",".join(str(v) for v in embedding) + "]"
    meta_json = json.dumps(metadata or {})
    sql = """
        INSERT INTO document_chunks (user_id, document_id, chunk_index, content, embedding, metadata)
        VALUES (%s, %s, %s, %s, %s::vector, %s::jsonb)
    """
    with conn.cursor() as cur:
        cur.execute(sql, (user_id, document_id, chunk_index, content, vec_str, meta_json))
