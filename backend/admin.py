"""管理后台接口（Blueprint）"""

from flask import Blueprint, jsonify, request, Response

from auth import admin_required
from models import (
    get_stats, list_users, set_user_status, set_user_role,
    reset_user_password, admin_list_readings, admin_delete_reading,
    validate_password, get_user_by_id, get_user_detail,
    list_readings_by_user, export_all_readings,
    log_admin_action, list_admin_logs,
    admin_get_reading, list_ai_usage, ai_usage_summary,
    list_login_attempts, clear_all_login_attempts, login_attempts_summary,
    find_users_for_cleanup, delete_users_cleanup,
    list_all_conversations, admin_get_messages,
)
from retriever import (
    list_dreams, add_dream, update_dream, delete_dream, get_dream,
)

admin_bp = Blueprint("admin", __name__, url_prefix="/api/admin")


def _page_args(default_size=20):
    try:
        page = max(1, int(request.args.get("page", 1)))
        page_size = min(100, max(1, int(request.args.get("page_size", default_size))))
    except ValueError:
        page, page_size = 1, default_size
    return page, page_size


def _admin_ip():
    """获取管理员客户端 IP（兼容反向代理）"""
    fwd = request.headers.get("X-Forwarded-For", "")
    if fwd:
        return fwd.split(",")[0].strip()
    return request.remote_addr or ""


def _log(action, target="", detail=""):
    """写入管理员操作审计日志"""
    u = request.current_user
    log_admin_action(
        u["user_id"], u.get("username", ""), action, target, detail, _admin_ip()
    )


@admin_bp.route("/stats", methods=["GET"])
@admin_required
def stats():
    return jsonify({"success": True, "stats": get_stats()})


@admin_bp.route("/users", methods=["GET"])
@admin_required
def users():
    page, page_size = _page_args()
    keyword = request.args.get("keyword", "").strip()
    items, total = list_users(keyword, page, page_size)
    return jsonify({
        "success": True, "users": items, "total": total,
        "page": page, "page_size": page_size,
    })


@admin_bp.route("/users/<int:user_id>/status", methods=["PUT"])
@admin_required
def user_status(user_id):
    if user_id == request.current_user["user_id"]:
        return jsonify({"success": False, "error": "不能修改自己的账号状态"}), 400
    data = request.get_json() or {}
    status = data.get("status")
    if status not in ("active", "disabled"):
        return jsonify({"success": False, "error": "状态参数错误"}), 400
    if not set_user_status(user_id, status):
        return jsonify({"success": False, "error": "用户不存在"}), 404
    _log("修改用户状态", f"用户#{user_id}", f"改为 {status}")
    return jsonify({"success": True})


@admin_bp.route("/users/<int:user_id>/role", methods=["PUT"])
@admin_required
def user_role(user_id):
    if user_id == request.current_user["user_id"]:
        return jsonify({"success": False, "error": "不能修改自己的角色"}), 400
    data = request.get_json() or {}
    role = data.get("role")
    if role not in ("user", "admin"):
        return jsonify({"success": False, "error": "角色参数错误"}), 400
    if not set_user_role(user_id, role):
        return jsonify({"success": False, "error": "用户不存在"}), 404
    _log("修改用户角色", f"用户#{user_id}", f"改为 {role}")
    return jsonify({"success": True})


@admin_bp.route("/users/<int:user_id>/password", methods=["PUT"])
@admin_required
def user_password(user_id):
    data = request.get_json() or {}
    password = (data.get("password") or "").strip()
    ok, msg = validate_password(password)
    if not ok:
        return jsonify({"success": False, "error": msg}), 400
    if not reset_user_password(user_id, password):
        return jsonify({"success": False, "error": "用户不存在"}), 404
    _log("重置用户密码", f"用户#{user_id}")
    return jsonify({"success": True})


@admin_bp.route("/readings", methods=["GET"])
@admin_required
def readings():
    page, page_size = _page_args()
    reading_type = request.args.get("type", "").strip()
    keyword = request.args.get("keyword", "").strip()
    items, total = admin_list_readings(page, page_size, reading_type, keyword)
    return jsonify({
        "success": True, "readings": items, "total": total,
        "page": page, "page_size": page_size,
    })


@admin_bp.route("/readings/<int:reading_id>", methods=["DELETE"])
@admin_required
def remove_reading(reading_id):
    if not admin_delete_reading(reading_id):
        return jsonify({"success": False, "error": "记录不存在"}), 404
    _log("删除解读记录", f"记录#{reading_id}")
    return jsonify({"success": True})


@admin_bp.route("/dreams", methods=["GET"])
@admin_required
def dreams():
    page, page_size = _page_args()
    keyword = request.args.get("keyword", "").strip()
    category = request.args.get("category", "").strip()
    items, total = list_dreams(keyword, category, page, page_size)
    return jsonify({
        "success": True, "items": items, "total": total,
        "page": page, "page_size": page_size,
    })


@admin_bp.route("/dreams", methods=["POST"])
@admin_required
def create_dream():
    data = request.get_json() or {}
    title = (data.get("title") or "").strip()
    category = (data.get("category") or "").strip()
    traditional = (data.get("traditional") or "").strip()
    psychology = (data.get("psychology") or "").strip()
    keywords = data.get("keywords") or []

    if not title or not category or not traditional or not psychology:
        return jsonify({"success": False, "error": "标题、分类、两种释义都不能为空"}), 400
    if isinstance(keywords, str):
        keywords = [k.strip() for k in keywords.split(",") if k.strip()]
    if not isinstance(keywords, list):
        return jsonify({"success": False, "error": "关键词格式错误"}), 400

    item = add_dream(title, category, keywords, traditional, psychology)
    _log("新增词条", f"词条#{item['id']}", title)
    return jsonify({"success": True, "item": item})


@admin_bp.route("/dreams/<dream_id>", methods=["PUT"])
@admin_required
def edit_dream(dream_id):
    if not get_dream(dream_id):
        return jsonify({"success": False, "error": "词条不存在"}), 404

    data = request.get_json() or {}
    fields = {}
    for key in ("title", "category", "traditional", "psychology"):
        if key in data:
            value = str(data[key]).strip()
            if not value:
                return jsonify({"success": False, "error": f"{key} 不能为空"}), 400
            fields[key] = value
    if "keywords" in data:
        keywords = data["keywords"]
        if isinstance(keywords, str):
            keywords = [k.strip() for k in keywords.split(",") if k.strip()]
        if not isinstance(keywords, list):
            return jsonify({"success": False, "error": "关键词格式错误"}), 400
        fields["keywords"] = keywords

    item = update_dream(dream_id, **fields)
    _log("编辑词条", f"词条#{dream_id}")
    return jsonify({"success": True, "item": item})


@admin_bp.route("/dreams/<dream_id>", methods=["DELETE"])
@admin_required
def remove_dream(dream_id):
    if not delete_dream(dream_id):
        return jsonify({"success": False, "error": "词条不存在"}), 404
    _log("删除词条", f"词条#{dream_id}")
    return jsonify({"success": True})


@admin_bp.route("/logs", methods=["GET"])
@admin_required
def logs():
    page, page_size = _page_args()
    keyword = request.args.get("keyword", "").strip()
    items, total = list_admin_logs(page, page_size, keyword)
    return jsonify({
        "success": True, "items": items, "total": total,
        "page": page, "page_size": page_size,
    })


@admin_bp.route("/users/<int:user_id>/detail", methods=["GET"])
@admin_required
def user_detail(user_id):
    detail = get_user_detail(user_id)
    if not detail:
        return jsonify({"success": False, "error": "用户不存在"}), 404
    return jsonify({"success": True, "user": detail})


@admin_bp.route("/users/<int:user_id>/readings", methods=["GET"])
@admin_required
def user_readings(user_id):
    if not get_user_by_id(user_id):
        return jsonify({"success": False, "error": "用户不存在"}), 404
    page, page_size = _page_args()
    items, total = list_readings_by_user(user_id, page, page_size)
    return jsonify({
        "success": True, "items": items, "total": total,
        "page": page, "page_size": page_size,
    })


@admin_bp.route("/readings/export", methods=["GET"])
@admin_required
def export_readings():
    import csv
    import io

    reading_type = request.args.get("type", "").strip()
    keyword = request.args.get("keyword", "").strip()
    rows = export_all_readings(reading_type, keyword)

    buf = io.StringIO()
    writer = csv.writer(buf)
    writer.writerow(["ID", "用户名", "类型", "输入", "结果", "时间"])
    for r in rows:
        writer.writerow([
            r["id"], r["username"], r["type"],
            r["input_data"], r["result"], r["created_at"],
        ])
    return Response(
        "﻿" + buf.getvalue(),
        mimetype="text/csv; charset=utf-8",
        headers={"Content-Disposition": "attachment; filename=readings.csv"},
    )


# ==================== 记录详情 ====================
@admin_bp.route("/readings/<int:reading_id>", methods=["GET"])
@admin_required
def reading_detail(reading_id):
    item = admin_get_reading(reading_id)
    if not item:
        return jsonify({"success": False, "error": "记录不存在"}), 404
    return jsonify({"success": True, "reading": item})


# ==================== AI 调用明细 ====================
@admin_bp.route("/ai-usage", methods=["GET"])
@admin_required
def ai_usage():
    page, page_size = _page_args()
    keyword = request.args.get("keyword", "").strip()
    endpoint = request.args.get("endpoint", "").strip()
    days = request.args.get("days", "").strip()
    items, total = list_ai_usage(keyword, endpoint, days or None, page, page_size)
    return jsonify({
        "success": True, "items": items, "total": total,
        "page": page, "page_size": page_size,
        "summary": ai_usage_summary(),
    })


# ==================== 登录安全 ====================
@admin_bp.route("/login-attempts", methods=["GET"])
@admin_required
def login_attempts():
    page, page_size = _page_args()
    keyword = request.args.get("keyword", "").strip()
    items, total = list_login_attempts(keyword, page, page_size)
    return jsonify({
        "success": True, "items": items, "total": total,
        "page": page, "page_size": page_size,
        "summary": login_attempts_summary(),
    })


@admin_bp.route("/login-attempts/clear", methods=["POST"])
@admin_required
def clear_login_attempts_api():
    clear_all_login_attempts()
    _log("清空登录失败记录")
    return jsonify({"success": True})


# ==================== 测试数据清理 ====================
def _cleanup_rules(body):
    keywords = body.get("keywords") or []
    if isinstance(keywords, str):
        keywords = [k.strip() for k in keywords.split(",") if k.strip()]
    return {
        "keywords": keywords,
        "start_date": (body.get("start_date") or "").strip(),
        "end_date": (body.get("end_date") or "").strip(),
        "no_readings": bool(body.get("no_readings")),
    }


@admin_bp.route("/cleanup/preview", methods=["POST"])
@admin_required
def cleanup_preview():
    body = request.get_json() or {}
    users = find_users_for_cleanup(**_cleanup_rules(body))
    total_readings = sum(u["reading_count"] for u in users)
    return jsonify({
        "success": True, "users": users, "total": len(users),
        "total_readings": total_readings,
    })


@admin_bp.route("/cleanup/execute", methods=["POST"])
@admin_required
def cleanup_execute():
    body = request.get_json() or {}
    users = find_users_for_cleanup(**_cleanup_rules(body))
    # 双保险：排除当前管理员
    me = request.current_user["user_id"]
    ids = [u["id"] for u in users if u["id"] != me]
    readings_deleted = sum(u["reading_count"] for u in users if u["id"] != me)
    deleted = delete_users_cleanup(ids)
    _log("清理测试数据", f"{deleted} 个用户", f"连带 {readings_deleted} 条解读记录")
    return jsonify({
        "success": True, "deleted": deleted, "readings_deleted": readings_deleted,
    })


# ==================== 会话消息（管理员查看） ====================
@admin_bp.route("/conversations", methods=["GET"])
@admin_required
def conversations():
    page, page_size = _page_args()
    keyword = request.args.get("keyword", "").strip()
    items, total = list_all_conversations(keyword, page, page_size)
    return jsonify({
        "success": True, "items": items, "total": total,
        "page": page, "page_size": page_size,
    })


@admin_bp.route("/conversations/<int:conversation_id>/messages", methods=["GET"])
@admin_required
def conversation_messages(conversation_id):
    items = admin_get_messages(conversation_id)
    return jsonify({"success": True, "items": items})
