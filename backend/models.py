"""数据库模型、迁移与数据访问"""

import hashlib
import os
import re
import sqlite3

DB_PATH = os.environ.get(
    "ZHANBU_DB_PATH",
    os.path.join(os.path.dirname(os.path.abspath(__file__)), "data.db"),
)

# 密码盐值（生产环境应从环境变量读取）
PASSWORD_SALT = os.environ.get("ZHANBU_PASSWORD_SALT", "zhanbu_salt_2024_graduation")


def get_db():
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON")
    # 多 worker / 并发写入时减少 database is locked
    conn.execute("PRAGMA journal_mode = WAL")
    conn.execute("PRAGMA busy_timeout = 5000")
    conn.execute("PRAGMA synchronous = NORMAL")
    return conn


def _columns(conn, table):
    return {row["name"] for row in conn.execute(f"PRAGMA table_info({table})").fetchall()}


def _add_column(conn, table, name, ddl):
    """幂等加列：老数据库升级时不丢数据"""
    if name not in _columns(conn, table):
        conn.execute(f"ALTER TABLE {table} ADD COLUMN {name} {ddl}")


def init_db():
    conn = get_db()
    cursor = conn.cursor()

    cursor.execute("""
        CREATE TABLE IF NOT EXISTS users (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            username TEXT UNIQUE NOT NULL,
            password_hash TEXT NOT NULL,
            role TEXT NOT NULL DEFAULT 'user',
            status TEXT NOT NULL DEFAULT 'active',
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
    """)

    cursor.execute("""
        CREATE TABLE IF NOT EXISTS readings (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id INTEGER NOT NULL,
            type TEXT NOT NULL,
            input_data TEXT NOT NULL,
            result TEXT NOT NULL,
            is_favorite INTEGER NOT NULL DEFAULT 0,
            tags TEXT NOT NULL DEFAULT '',
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
        )
    """)

    # 老版本数据库升级
    _add_column(conn, "users", "role", "TEXT NOT NULL DEFAULT 'user'")
    _add_column(conn, "users", "status", "TEXT NOT NULL DEFAULT 'active'")
    _add_column(conn, "users", "birth_date", "TEXT")
    _add_column(conn, "readings", "is_favorite", "INTEGER NOT NULL DEFAULT 0")
    _add_column(conn, "readings", "tags", "TEXT NOT NULL DEFAULT ''")

    cursor.execute("""
        CREATE TABLE IF NOT EXISTS conversations (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id INTEGER NOT NULL,
            title TEXT NOT NULL DEFAULT '新的对话',
            context_type TEXT NOT NULL DEFAULT '',
            context_id INTEGER,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
        )
    """)

    cursor.execute("""
        CREATE TABLE IF NOT EXISTS messages (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            conversation_id INTEGER NOT NULL,
            role TEXT NOT NULL,
            content TEXT NOT NULL,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE
        )
    """)

    cursor.execute("""
        CREATE TABLE IF NOT EXISTS fortune_cache (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            sign TEXT NOT NULL,
            date TEXT NOT NULL,
            content TEXT NOT NULL,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            UNIQUE (sign, date)
        )
    """)

    cursor.execute("""
        CREATE TABLE IF NOT EXISTS ai_usage (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id INTEGER,
            endpoint TEXT NOT NULL,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
    """)

    # 登录失败记录（防暴力破解）
    cursor.execute("""
        CREATE TABLE IF NOT EXISTS login_attempts (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            username TEXT NOT NULL,
            ip TEXT NOT NULL DEFAULT '',
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
    """)

    # 管理员操作审计日志
    cursor.execute("""
        CREATE TABLE IF NOT EXISTS admin_logs (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            admin_id INTEGER NOT NULL,
            admin_name TEXT NOT NULL,
            action TEXT NOT NULL,
            target TEXT NOT NULL DEFAULT '',
            detail TEXT NOT NULL DEFAULT '',
            ip TEXT NOT NULL DEFAULT '',
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
    """)

    cursor.execute("CREATE INDEX IF NOT EXISTS idx_readings_user ON readings(user_id, created_at)")
    cursor.execute("CREATE INDEX IF NOT EXISTS idx_messages_conv ON messages(conversation_id, id)")
    cursor.execute("CREATE INDEX IF NOT EXISTS idx_ai_usage_time ON ai_usage(created_at)")
    cursor.execute("CREATE INDEX IF NOT EXISTS idx_login_attempts_user ON login_attempts(username, created_at)")
    cursor.execute("CREATE INDEX IF NOT EXISTS idx_admin_logs_time ON admin_logs(created_at)")

    conn.commit()
    conn.close()


def hash_password(password):
    """SHA256 + 盐值哈希"""
    salted = password + PASSWORD_SALT
    return hashlib.sha256(salted.encode()).hexdigest()


def validate_password(password):
    """密码强度校验：至少 8 位，且同时包含字母和数字"""
    if len(password) < 8:
        return False, "密码至少需要 8 位"
    if not re.search(r"[A-Za-z]", password):
        return False, "密码需包含至少一个字母"
    if not re.search(r"\d", password):
        return False, "密码需包含至少一个数字"
    return True, ""


# ==================== 用户 ====================
def create_user(username, password, role="user"):
    conn = get_db()
    try:
        conn.execute(
            "INSERT INTO users (username, password_hash, role) VALUES (?, ?, ?)",
            (username, hash_password(password), role),
        )
        conn.commit()
        return True
    except sqlite3.IntegrityError:
        return False
    finally:
        conn.close()


def verify_user(username, password):
    conn = get_db()
    user = conn.execute(
        "SELECT id, username, password_hash, role, status, birth_date FROM users WHERE username = ?",
        (username,),
    ).fetchone()
    conn.close()

    if user and user["status"] == "active" and user["password_hash"] == hash_password(password):
        return {
            "id": user["id"],
            "username": user["username"],
            "role": user["role"],
            "birth_date": user["birth_date"],
        }
    return None


def get_user_by_id(user_id):
    conn = get_db()
    user = conn.execute(
        "SELECT id, username, role, status, birth_date, created_at FROM users WHERE id = ?",
        (user_id,),
    ).fetchone()
    conn.close()
    return dict(user) if user else None


def set_user_birth_date(user_id, birth_date):
    conn = get_db()
    cursor = conn.execute(
        "UPDATE users SET birth_date = ? WHERE id = ?", (birth_date, user_id)
    )
    conn.commit()
    conn.close()
    return cursor.rowcount > 0


def set_user_status(user_id, status):
    conn = get_db()
    cursor = conn.execute("UPDATE users SET status = ? WHERE id = ?", (status, user_id))
    conn.commit()
    conn.close()
    return cursor.rowcount > 0


def set_user_role(user_id, role):
    conn = get_db()
    cursor = conn.execute("UPDATE users SET role = ? WHERE id = ?", (role, user_id))
    conn.commit()
    conn.close()
    return cursor.rowcount > 0


def reset_user_password(user_id, new_password):
    conn = get_db()
    cursor = conn.execute(
        "UPDATE users SET password_hash = ? WHERE id = ?",
        (hash_password(new_password), user_id),
    )
    conn.commit()
    conn.close()
    return cursor.rowcount > 0


# ==================== 登录防暴力破解 ====================
def record_login_attempt(username, ip=""):
    conn = get_db()
    conn.execute(
        "INSERT INTO login_attempts (username, ip) VALUES (?, ?)", (username, ip)
    )
    # 清理 2 小时前的旧记录，避免表无限增长
    conn.execute("DELETE FROM login_attempts WHERE created_at < datetime('now', '-2 hours')")
    conn.commit()
    conn.close()


def count_login_failures(username, minutes=15):
    conn = get_db()
    row = conn.execute(
        """SELECT COUNT(*) AS c FROM login_attempts
           WHERE username = ? AND created_at >= datetime('now', ?)""",
        (username, f"-{minutes} minutes"),
    ).fetchone()
    conn.close()
    return row["c"]


def clear_login_attempts(username):
    conn = get_db()
    conn.execute("DELETE FROM login_attempts WHERE username = ?", (username,))
    conn.commit()
    conn.close()


def list_login_attempts(keyword="", page=1, page_size=20):
    conn = get_db()
    if keyword:
        like = f"%{keyword}%"
        rows = conn.execute(
            """SELECT * FROM login_attempts WHERE username LIKE ?
               ORDER BY id DESC LIMIT ? OFFSET ?""",
            (like, page_size, (page - 1) * page_size),
        ).fetchall()
        total = conn.execute(
            "SELECT COUNT(*) AS c FROM login_attempts WHERE username LIKE ?", (like,)
        ).fetchone()["c"]
    else:
        rows = conn.execute(
            "SELECT * FROM login_attempts ORDER BY id DESC LIMIT ? OFFSET ?",
            (page_size, (page - 1) * page_size),
        ).fetchall()
        total = conn.execute("SELECT COUNT(*) AS c FROM login_attempts").fetchone()["c"]
    conn.close()
    return [dict(r) for r in rows], total


def clear_all_login_attempts():
    conn = get_db()
    conn.execute("DELETE FROM login_attempts")
    conn.commit()
    conn.close()


def login_attempts_summary():
    conn = get_db()
    total = conn.execute("SELECT COUNT(*) AS c FROM login_attempts").fetchone()["c"]
    recent = conn.execute(
        "SELECT COUNT(*) AS c FROM login_attempts WHERE created_at >= datetime('now', '-15 minutes')"
    ).fetchone()["c"]
    conn.close()
    return {"total": total, "recent": recent}


def get_user_detail(user_id):
    conn = get_db()
    user = conn.execute(
        """SELECT id, username, role, status, birth_date, created_at
           FROM users WHERE id = ?""",
        (user_id,),
    ).fetchone()
    if not user:
        conn.close()
        return None
    reading_count = conn.execute(
        "SELECT COUNT(*) AS c FROM readings WHERE user_id = ?", (user_id,)
    ).fetchone()["c"]
    last = conn.execute(
        "SELECT created_at FROM readings WHERE user_id = ? ORDER BY id DESC LIMIT 1",
        (user_id,),
    ).fetchone()
    conn.close()
    detail = dict(user)
    detail["reading_count"] = reading_count
    detail["last_reading_at"] = last["created_at"] if last else None
    return detail


def list_readings_by_user(user_id, page=1, page_size=20):
    conn = get_db()
    rows = conn.execute(
        """SELECT id, type, input_data, result, created_at FROM readings
           WHERE user_id = ? ORDER BY id DESC LIMIT ? OFFSET ?""",
        (user_id, page_size, (page - 1) * page_size),
    ).fetchall()
    total = conn.execute(
        "SELECT COUNT(*) AS c FROM readings WHERE user_id = ?", (user_id,)
    ).fetchone()["c"]
    conn.close()
    return [dict(r) for r in rows], total


def find_users_for_cleanup(keywords=None, start_date="", end_date="", no_readings=False):
    """按规则筛选可清理用户（排除管理员），返回用户及其解读记录数"""
    clauses = ["role != 'admin'"]
    params = []
    if keywords:
        kw_clauses = []
        for kw in keywords:
            kw = (kw or "").strip()
            if kw:
                kw_clauses.append("username LIKE ?")
                params.append(f"%{kw}%")
        if kw_clauses:
            clauses.append("(" + " OR ".join(kw_clauses) + ")")
    if start_date:
        clauses.append("created_at >= ?")
        params.append(start_date)
    if end_date:
        clauses.append("created_at <= ?")
        params.append(end_date + " 23:59:59")
    where = " AND ".join(clauses)
    conn = get_db()
    rows = conn.execute(
        f"""SELECT id, username, created_at,
                   (SELECT COUNT(*) FROM readings r WHERE r.user_id = u.id) AS reading_count
            FROM users u WHERE {where} ORDER BY u.id DESC""",
        params,
    ).fetchall()
    conn.close()
    result = [dict(r) for r in rows]
    if no_readings:
        result = [u for u in result if u["reading_count"] == 0]
    return result


def delete_users_cleanup(user_ids):
    """删除指定用户（排除管理员），级联清理其解读/会话。返回删除用户数"""
    if not user_ids:
        return 0
    placeholders = ",".join("?" * len(user_ids))
    conn = get_db()
    cur = conn.execute(
        f"DELETE FROM users WHERE id IN ({placeholders}) AND role != 'admin'",
        user_ids,
    )
    deleted = cur.rowcount
    conn.commit()
    conn.close()
    return deleted


def list_users(keyword="", page=1, page_size=20):
    conn = get_db()
    offset = (page - 1) * page_size
    if keyword:
        like = f"%{keyword}%"
        rows = conn.execute(
            """SELECT id, username, role, status, created_at FROM users
               WHERE username LIKE ? ORDER BY id DESC LIMIT ? OFFSET ?""",
            (like, page_size, offset),
        ).fetchall()
        total = conn.execute(
            "SELECT COUNT(*) AS c FROM users WHERE username LIKE ?", (like,)
        ).fetchone()["c"]
    else:
        rows = conn.execute(
            """SELECT id, username, role, status, created_at FROM users
               ORDER BY id DESC LIMIT ? OFFSET ?""",
            (page_size, offset),
        ).fetchall()
        total = conn.execute("SELECT COUNT(*) AS c FROM users").fetchone()["c"]
    conn.close()
    return [dict(r) for r in rows], total


# ==================== 历史记录 ====================
def save_reading(user_id, reading_type, input_data, result):
    conn = get_db()
    cursor = conn.execute(
        "INSERT INTO readings (user_id, type, input_data, result) VALUES (?, ?, ?, ?)",
        (user_id, reading_type, input_data, result),
    )
    conn.commit()
    reading_id = cursor.lastrowid
    conn.close()
    return reading_id


def _history_where(user_id, reading_type=None, keyword="", favorite=False):
    clauses = ["user_id = ?"]
    params = [user_id]
    if reading_type:
        clauses.append("type = ?")
        params.append(reading_type)
    if keyword:
        clauses.append("(input_data LIKE ? OR result LIKE ? OR tags LIKE ?)")
        like = f"%{keyword}%"
        params.extend([like, like, like])
    if favorite:
        clauses.append("is_favorite = 1")
    return " AND ".join(clauses), params


def get_readings(user_id, reading_type=None, limit=50, offset=0,
                 keyword="", favorite=False):
    where, params = _history_where(user_id, reading_type, keyword, favorite)
    conn = get_db()
    rows = conn.execute(
        f"""SELECT id, type, input_data, result, is_favorite, tags, created_at
            FROM readings WHERE {where} ORDER BY created_at DESC, id DESC
            LIMIT ? OFFSET ?""",
        (*params, limit, offset),
    ).fetchall()
    conn.close()
    return [dict(r) for r in rows]


def count_readings(user_id, reading_type=None, keyword="", favorite=False):
    where, params = _history_where(user_id, reading_type, keyword, favorite)
    conn = get_db()
    total = conn.execute(
        f"SELECT COUNT(*) AS c FROM readings WHERE {where}", params
    ).fetchone()["c"]
    conn.close()
    return total


def get_reading(user_id, reading_id):
    conn = get_db()
    row = conn.execute(
        """SELECT id, type, input_data, result, is_favorite, tags, created_at
           FROM readings WHERE id = ? AND user_id = ?""",
        (reading_id, user_id),
    ).fetchone()
    conn.close()
    return dict(row) if row else None


def set_reading_favorite(user_id, reading_id, favorite):
    conn = get_db()
    cursor = conn.execute(
        "UPDATE readings SET is_favorite = ? WHERE id = ? AND user_id = ?",
        (1 if favorite else 0, reading_id, user_id),
    )
    conn.commit()
    conn.close()
    return cursor.rowcount > 0


def update_reading_tags(user_id, reading_id, tags):
    conn = get_db()
    cursor = conn.execute(
        "UPDATE readings SET tags = ? WHERE id = ? AND user_id = ?",
        (tags, reading_id, user_id),
    )
    conn.commit()
    conn.close()
    return cursor.rowcount > 0


def delete_reading(user_id, reading_id):
    conn = get_db()
    cursor = conn.execute(
        "DELETE FROM readings WHERE id = ? AND user_id = ?", (reading_id, user_id)
    )
    conn.commit()
    conn.close()
    return cursor.rowcount > 0


def admin_list_readings(page=1, page_size=20, reading_type="", keyword=""):
    clauses, params = [], []
    if reading_type:
        clauses.append("r.type = ?")
        params.append(reading_type)
    if keyword:
        clauses.append("(r.input_data LIKE ? OR r.result LIKE ? OR u.username LIKE ?)")
        like = f"%{keyword}%"
        params.extend([like, like, like])
    where = ("WHERE " + " AND ".join(clauses)) if clauses else ""
    conn = get_db()
    rows = conn.execute(
        f"""SELECT r.id, r.type, r.input_data, r.result, r.created_at,
                   u.username
            FROM readings r JOIN users u ON u.id = r.user_id
            {where} ORDER BY r.id DESC LIMIT ? OFFSET ?""",
        (*params, page_size, (page - 1) * page_size),
    ).fetchall()
    total = conn.execute(
        f"""SELECT COUNT(*) AS c FROM readings r JOIN users u ON u.id = r.user_id {where}""",
        params,
    ).fetchone()["c"]
    conn.close()
    return [dict(r) for r in rows], total


def admin_delete_reading(reading_id):
    conn = get_db()
    cursor = conn.execute("DELETE FROM readings WHERE id = ?", (reading_id,))
    conn.commit()
    conn.close()
    return cursor.rowcount > 0


def export_all_readings(reading_type="", keyword=""):
    """按筛选条件导出全部解读记录（管理员用）"""
    clauses, params = [], []
    if reading_type:
        clauses.append("r.type = ?")
        params.append(reading_type)
    if keyword:
        clauses.append("(r.input_data LIKE ? OR r.result LIKE ? OR u.username LIKE ?)")
        like = f"%{keyword}%"
        params.extend([like, like, like])
    where = ("WHERE " + " AND ".join(clauses)) if clauses else ""
    conn = get_db()
    rows = conn.execute(
        f"""SELECT r.id, u.username, r.type, r.input_data, r.result, r.created_at
            FROM readings r JOIN users u ON u.id = r.user_id
            {where} ORDER BY r.id DESC""",
        params,
    ).fetchall()
    conn.close()
    return [dict(r) for r in rows]


def admin_get_reading(reading_id):
    conn = get_db()
    row = conn.execute(
        """SELECT r.id, r.type, r.input_data, r.result, r.created_at, u.username
           FROM readings r JOIN users u ON u.id = r.user_id
           WHERE r.id = ?""",
        (reading_id,),
    ).fetchone()
    conn.close()
    return dict(row) if row else None


# ==================== 对话 ====================
def create_conversation(user_id, title="新的对话", context_type="", context_id=None):
    conn = get_db()
    cursor = conn.execute(
        """INSERT INTO conversations (user_id, title, context_type, context_id)
           VALUES (?, ?, ?, ?)""",
        (user_id, title[:50], context_type, context_id),
    )
    conn.commit()
    conversation_id = cursor.lastrowid
    conn.close()
    return conversation_id


def get_conversation(user_id, conversation_id):
    conn = get_db()
    row = conn.execute(
        "SELECT * FROM conversations WHERE id = ? AND user_id = ?",
        (conversation_id, user_id),
    ).fetchone()
    conn.close()
    return dict(row) if row else None


def add_message(conversation_id, role, content):
    conn = get_db()
    conn.execute(
        "INSERT INTO messages (conversation_id, role, content) VALUES (?, ?, ?)",
        (conversation_id, role, content),
    )
    conn.execute(
        "UPDATE conversations SET updated_at = CURRENT_TIMESTAMP WHERE id = ?",
        (conversation_id,),
    )
    conn.commit()
    conn.close()


def get_messages(conversation_id, limit=30):
    conn = get_db()
    rows = conn.execute(
        """SELECT role, content FROM messages WHERE conversation_id = ?
           ORDER BY id ASC LIMIT ?""",
        (conversation_id, limit),
    ).fetchall()
    conn.close()
    return [dict(r) for r in rows]


def update_conversation_context(conversation_id, context_type="", context_id=None):
    """记录会话最近关联的解读记录，供后续追问带上 reading_id"""
    conn = get_db()
    conn.execute(
        """UPDATE conversations SET context_type = ?, context_id = ?,
           updated_at = CURRENT_TIMESTAMP WHERE id = ?""",
        (context_type or "", context_id, conversation_id),
    )
    conn.commit()
    conn.close()


def list_conversations(user_id, limit=20):
    conn = get_db()
    rows = conn.execute(
        """SELECT id, title, context_type, context_id, updated_at
           FROM conversations WHERE user_id = ?
           ORDER BY updated_at DESC LIMIT ?""",
        (user_id, limit),
    ).fetchall()
    conn.close()
    return [dict(r) for r in rows]


def list_all_conversations(keyword="", page=1, page_size=20):
    """管理员查看全部会话列表（含用户与消息数）"""
    clauses, params = [], []
    if keyword:
        clauses.append("(u.username LIKE ? OR c.title LIKE ?)")
        like = f"%{keyword}%"
        params.extend([like, like])
    where = ("WHERE " + " AND ".join(clauses)) if clauses else ""
    conn = get_db()
    rows = conn.execute(
        f"""SELECT c.id, c.title, c.updated_at, c.context_type, c.context_id,
                   (SELECT COUNT(*) FROM messages m WHERE m.conversation_id = c.id) AS message_count,
                   u.username
            FROM conversations c JOIN users u ON u.id = c.user_id
            {where} ORDER BY c.updated_at DESC LIMIT ? OFFSET ?""",
        (*params, page_size, (page - 1) * page_size),
    ).fetchall()
    total = conn.execute(
        f"""SELECT COUNT(*) AS c FROM conversations c
            JOIN users u ON u.id = c.user_id {where}""",
        params,
    ).fetchone()["c"]
    conn.close()
    return [dict(r) for r in rows], total


def admin_get_messages(conversation_id, limit=200):
    """管理员查看会话消息流（含时间）"""
    conn = get_db()
    rows = conn.execute(
        """SELECT role, content, created_at FROM messages
           WHERE conversation_id = ? ORDER BY id ASC LIMIT ?""",
        (conversation_id, limit),
    ).fetchall()
    conn.close()
    return [dict(r) for r in rows]


# ==================== 每日运势缓存 ====================
def get_fortune_cache(sign, date):
    conn = get_db()
    row = conn.execute(
        "SELECT content FROM fortune_cache WHERE sign = ? AND date = ?", (sign, date)
    ).fetchone()
    conn.close()
    return row["content"] if row else None


def save_fortune_cache(sign, date, content):
    conn = get_db()
    conn.execute(
        """INSERT INTO fortune_cache (sign, date, content) VALUES (?, ?, ?)
           ON CONFLICT(sign, date) DO UPDATE SET content = excluded.content""",
        (sign, date, content),
    )
    conn.commit()
    conn.close()


# ==================== AI 调用统计 ====================
def log_ai_usage(user_id, endpoint):
    conn = get_db()
    conn.execute(
        "INSERT INTO ai_usage (user_id, endpoint) VALUES (?, ?)", (user_id, endpoint)
    )
    conn.commit()
    conn.close()


def list_ai_usage(keyword="", endpoint="", days=None, page=1, page_size=20):
    clauses, params = [], []
    if keyword:
        clauses.append("u.username LIKE ?")
        params.append(f"%{keyword}%")
    if endpoint:
        clauses.append("a.endpoint = ?")
        params.append(endpoint)
    if days:
        clauses.append("a.created_at >= datetime('now', ?)")
        params.append(f"-{int(days)} days")
    where = ("WHERE " + " AND ".join(clauses)) if clauses else ""
    conn = get_db()
    rows = conn.execute(
        f"""SELECT a.id, a.endpoint, a.created_at, u.username
            FROM ai_usage a LEFT JOIN users u ON u.id = a.user_id
            {where} ORDER BY a.id DESC LIMIT ? OFFSET ?""",
        (*params, page_size, (page - 1) * page_size),
    ).fetchall()
    total = conn.execute(
        f"""SELECT COUNT(*) AS c FROM ai_usage a
            LEFT JOIN users u ON u.id = a.user_id {where}""",
        params,
    ).fetchone()["c"]
    conn.close()
    return [dict(r) for r in rows], total


def ai_usage_summary():
    conn = get_db()
    total = conn.execute("SELECT COUNT(*) AS c FROM ai_usage").fetchone()["c"]
    today = conn.execute(
        "SELECT COUNT(*) AS c FROM ai_usage WHERE date(created_at) = date('now')"
    ).fetchone()["c"]
    week = conn.execute(
        "SELECT COUNT(*) AS c FROM ai_usage WHERE created_at >= datetime('now', '-6 days')"
    ).fetchone()["c"]
    endpoints = [dict(r) for r in conn.execute(
        "SELECT endpoint, COUNT(*) AS count FROM ai_usage GROUP BY endpoint ORDER BY count DESC"
    ).fetchall()]
    conn.close()
    return {"total": total, "today": today, "week": week, "endpoints": endpoints}


def get_stats():
    conn = get_db()
    today = conn.execute(
        "SELECT COUNT(DISTINCT user_id) AS c FROM readings WHERE date(created_at) = date('now')"
    ).fetchone()["c"]
    total_users = conn.execute("SELECT COUNT(*) AS c FROM users").fetchone()["c"]
    total_readings = conn.execute("SELECT COUNT(*) AS c FROM readings").fetchone()["c"]
    total_ai = conn.execute("SELECT COUNT(*) AS c FROM ai_usage").fetchone()["c"]
    today_ai = conn.execute(
        "SELECT COUNT(*) AS c FROM ai_usage WHERE date(created_at) = date('now')"
    ).fetchone()["c"]
    week_new_users = conn.execute(
        "SELECT COUNT(*) AS c FROM users WHERE created_at >= date('now', '-6 days')"
    ).fetchone()["c"]

    by_type = [dict(r) for r in conn.execute(
        "SELECT type, COUNT(*) AS count FROM readings GROUP BY type ORDER BY count DESC"
    ).fetchall()]

    daily = [dict(r) for r in conn.execute(
        """SELECT date(created_at) AS day, COUNT(*) AS count FROM readings
           WHERE created_at >= date('now', '-6 days')
           GROUP BY date(created_at) ORDER BY day ASC"""
    ).fetchall()]

    daily_users = [dict(r) for r in conn.execute(
        """SELECT date(created_at) AS day, COUNT(DISTINCT user_id) AS count FROM readings
           WHERE created_at >= date('now', '-6 days')
           GROUP BY date(created_at) ORDER BY day ASC"""
    ).fetchall()]

    ai_endpoints = [dict(r) for r in conn.execute(
        "SELECT endpoint, COUNT(*) AS count FROM ai_usage GROUP BY endpoint ORDER BY count DESC"
    ).fetchall()]

    conn.close()
    return {
        "total_users": total_users,
        "today_active": today,
        "total_readings": total_readings,
        "total_ai": total_ai,
        "today_ai": today_ai,
        "week_new_users": week_new_users,
        "by_type": by_type,
        "daily": daily,
        "daily_users": daily_users,
        "ai_endpoints": ai_endpoints,
    }


# ==================== 管理员操作日志 ====================
def log_admin_action(admin_id, admin_name, action, target="", detail="", ip=""):
    conn = get_db()
    conn.execute(
        """INSERT INTO admin_logs (admin_id, admin_name, action, target, detail, ip)
           VALUES (?, ?, ?, ?, ?, ?)""",
        (admin_id, admin_name, action, target, detail, ip),
    )
    conn.commit()
    conn.close()


def list_admin_logs(page=1, page_size=20, keyword=""):
    conn = get_db()
    if keyword:
        like = f"%{keyword}%"
        cond = "admin_name LIKE ? OR action LIKE ? OR target LIKE ? OR detail LIKE ?"
        rows = conn.execute(
            f"""SELECT * FROM admin_logs WHERE {cond}
                ORDER BY id DESC LIMIT ? OFFSET ?""",
            (like, like, like, like, page_size, (page - 1) * page_size),
        ).fetchall()
        total = conn.execute(
            f"SELECT COUNT(*) AS c FROM admin_logs WHERE {cond}",
            (like, like, like, like),
        ).fetchone()["c"]
    else:
        rows = conn.execute(
            "SELECT * FROM admin_logs ORDER BY id DESC LIMIT ? OFFSET ?",
            (page_size, (page - 1) * page_size),
        ).fetchall()
        total = conn.execute("SELECT COUNT(*) AS c FROM admin_logs").fetchone()["c"]
    conn.close()
    return [dict(r) for r in rows], total


# 启动时初始化
init_db()
