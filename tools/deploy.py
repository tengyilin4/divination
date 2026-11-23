"""阿里云 ECS 部署工具（观象后端）。

用法：
    GXS_PWD=服务器root密码 python tools/deploy.py info     # 看服务器系统
    GXS_PWD=... python tools/deploy.py upload               # 上传代码
    GXS_PWD=... python tools/deploy.py setup                # 装环境 + 依赖
    GXS_PWD=... python tools/deploy.py start                # 配 systemd 并启动
    GXS_PWD=... python tools/deploy.py check                # 验证健康
    GXS_PWD=... python tools/deploy.py all                  # 依次执行以上
"""
import base64
import os
import posixpath
import sys

import paramiko

HOST = "8.136.153.12"
USER = "root"


def _load_pwd():
    """优先读环境变量 GXS_PWD，其次读同目录 .server_pass.txt（已被 .gitignore 忽略）。"""
    pwd = os.environ.get("GXS_PWD", "")
    if pwd:
        return pwd
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), ".server_pass.txt")
    if os.path.exists(path):
        with open(path, encoding="utf-8") as f:
            return f.read().strip()
    return ""


PWD = _load_pwd()

LOCAL_ROOT = r"D:/桌面/占卜"
REMOTE_ROOT = "/root/guanxiang"

# app.py 的 FRONTEND_DIR 指向项目根，前端文件也放根目录
FRONTEND_ITEMS = [
    "index.html", "bazi.html", "ziwei.html", "tarot.html", "dream.html",
    "zodiac.html", "history.html", "settings.html", "auth.html", "admin.html",
    "manifest.json", "sw.js", "css", "js", "icons",
]

SKIP_DIRS = {"__pycache__", ".pytest_cache", "tests", ".git", "node_modules", ".venv", "venv"}
SKIP_FILES = {".env", ".coverage"}
SKIP_SUFFIX = (".pyc", ".db", ".log")

SERVICE = """[Unit]
Description=Guanxiang Backend
After=network.target

[Service]
WorkingDirectory=/root/guanxiang/backend
EnvironmentFile=/root/guanxiang/backend/.env
ExecStart=/root/guanxiang/venv/bin/gunicorn -w 2 -b 0.0.0.0:5001 app:app
Restart=always
RestartSec=3

[Install]
WantedBy=multi-user.target
"""

SETUP_SCRIPT = """set -e
export DEBIAN_FRONTEND=noninteractive
echo '=== apt update ==='
apt update -y
echo '=== 安装 python / curl ==='
apt install -y python3 python3-venv python3-pip curl gnupg
echo '=== 安装 Node.js 18 ==='
curl -fsSL https://deb.nodesource.com/setup_18.x | bash -
apt install -y nodejs
echo '=== 虚拟环境 + 依赖 ==='
cd /root/guanxiang
python3 -m venv venv
venv/bin/pip install --upgrade pip -q
venv/bin/pip install -r backend/requirements.txt
echo '=== 环境就绪 ==='
node -v
venv/bin/gunicorn --version
"""


def connect():
    if not PWD:
        sys.exit("请先设置环境变量 GXS_PWD")
    client = paramiko.SSHClient()
    client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    client.connect(HOST, username=USER, password=PWD, timeout=20)
    return client


def run(client, cmd, timeout=900):
    print(f"\n$ {cmd[:100]}")
    _, out, err = client.exec_command(cmd, timeout=timeout)
    o = out.read().decode("utf-8", "ignore")
    e = err.read().decode("utf-8", "ignore")
    rc = out.channel.recv_exit_status()
    if o:
        print(o, end="")
    if e:
        print("[stderr] " + e, end="")
    print(f"[exit {rc}]")
    return rc


def mkdirs(sftp, path):
    cur = "/"
    for part in path.strip("/").split("/"):
        cur = posixpath.join(cur, part)
        try:
            sftp.stat(cur)
        except IOError:
            sftp.mkdir(cur)


def put_file(sftp, local, remote):
    mkdirs(sftp, posixpath.dirname(remote))
    sftp.put(local, remote)


def upload_tree(sftp, local_dir, remote_dir):
    count = 0
    for root, dirs, files in os.walk(local_dir):
        dirs[:] = [d for d in dirs if d not in SKIP_DIRS]
        rel = os.path.relpath(root, local_dir)
        rdir = remote_dir if rel == "." else posixpath.join(remote_dir, rel.replace(os.sep, "/"))
        for f in files:
            if f in SKIP_FILES or f.endswith(SKIP_SUFFIX):
                continue
            put_file(sftp, os.path.join(root, f), posixpath.join(rdir, f))
            count += 1
    return count


def cmd_upload(client):
    sftp = client.open_sftp()
    total = upload_tree(sftp, os.path.join(LOCAL_ROOT, "backend"),
                        posixpath.join(REMOTE_ROOT, "backend"))
    for item in FRONTEND_ITEMS:
        src = os.path.join(LOCAL_ROOT, item)
        if not os.path.exists(src):
            continue
        dst = posixpath.join(REMOTE_ROOT, item)
        if os.path.isdir(src):
            total += upload_tree(sftp, src, dst)
        else:
            put_file(sftp, src, dst)
            total += 1
    env_local = os.path.join(LOCAL_ROOT, "backend", ".env")
    if os.path.exists(env_local):
        put_file(sftp, env_local, posixpath.join(REMOTE_ROOT, "backend", ".env"))
        print("已上传 .env（含 AI 密钥）")
    sftp.close()
    print(f"\n共上传 {total} 个文件")


def cmd_setup(client):
    run(client, SETUP_SCRIPT)


def cmd_start(client):
    b64 = base64.b64encode(SERVICE.encode()).decode()
    run(client, f"echo '{b64}' | base64 -d > /etc/systemd/system/guanxiang.service")
    run(client, "systemctl daemon-reload && systemctl enable guanxiang && systemctl restart guanxiang")
    run(client, "sleep 3; systemctl status guanxiang --no-pager | head -15")


def cmd_check(client):
    run(client, "curl -s http://127.0.0.1:5001/api/health; echo; "
                "curl -s -o /dev/null -w '首页 HTTP %{http_code}\\n' http://127.0.0.1:5001/")


def cmd_info(client):
    run(client, "cat /etc/os-release | head -3; echo '---'; uname -m; nproc; "
                "free -m | head -2; echo '---'; node -v 2>/dev/null || echo 'node 未安装'; "
                "python3 -V")


def main():
    steps = {
        "info": cmd_info,
        "upload": cmd_upload,
        "setup": cmd_setup,
        "start": cmd_start,
        "check": cmd_check,
    }
    action = sys.argv[1] if len(sys.argv) > 1 else "info"
    client = connect()
    try:
        if action == "all":
            for name in ("info", "upload", "setup", "start", "check"):
                print(f"\n########## {name} ##########")
                steps[name](client)
        elif action in steps:
            steps[action](client)
        else:
            print("未知步骤：" + action)
    finally:
        client.close()


if __name__ == "__main__":
    main()
