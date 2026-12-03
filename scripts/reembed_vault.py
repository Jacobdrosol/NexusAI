"""Re-embed every existing vault chunk with the configured embedding backend.

Use after enabling semantic embeddings so stored chunk vectors and query
vectors share the same model/dimension. Falls back to hash embeddings when the
backend is unreachable, in which case the vault keeps working as before.

Run inside the control-plane environment, from the repo root:

    python -m scripts.reembed_vault
"""

import json
import os
import sqlite3
import sys
from pathlib import Path

from shared.embedding_client import embed_texts


def _db_path() -> str:
    url = (os.environ.get("DATABASE_URL") or "").strip()
    for prefix in ("sqlite+aiosqlite:///", "sqlite:///"):
        if url.startswith(prefix):
            return url[len(prefix):]
    if url:
        return url
    override = (os.environ.get("NEXUSAI_DB_PATH") or "").strip()
    if override:
        return override
    return str(Path(__file__).resolve().parent.parent / "data" / "nexusai.db")


def main() -> int:
    path = _db_path()
    if not Path(path).exists():
        print(f"database not found: {path}", file=sys.stderr)
        return 2
    conn = sqlite3.connect(path, timeout=60)
    try:
        rows = conn.execute("SELECT id, content FROM vault_chunks").fetchall()
        total = len(rows)
        print(f"chunks {total}", flush=True)
        batch = 32
        done = 0
        for i in range(0, total, batch):
            part = rows[i:i + batch]
            vectors = embed_texts([str(r[1] or "") for r in part])
            for row, vec in zip(part, vectors):
                conn.execute("UPDATE vault_chunks SET embedding=? WHERE id=?", (json.dumps(vec), row[0]))
            conn.commit()
            done += len(part)
            print(f"reembedded {done}/{total}", flush=True)
        print("DONE", flush=True)
    finally:
        conn.close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
