"""在阿里云 ECS 上执行命令（密码从环境变量 GXS_PWD 读取，避免落盘）。

用法：
    GXS_PWD=密码 python tools/ssh_run.py "要执行的命令"
"""
import os
import sys

import paramiko

HOST = "8.136.153.12"
USER = os.environ.get("GXS_USER", "root")
PWD = os.environ.get("GXS_PWD", "")


def run(cmd, timeout=180):
    client = paramiko.SSHClient()
    client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    client.connect(HOST, username=USER, password=PWD, timeout=20)
    try:
        _, stdout, stderr = client.exec_command(cmd, timeout=timeout)
        out = stdout.read().decode("utf-8", "ignore")
        err = stderr.read().decode("utf-8", "ignore")
        code = stdout.channel.recv_exit_status()
        return code, out, err
    finally:
        client.close()


if __name__ == "__main__":
    command = sys.argv[1] if len(sys.argv) > 1 else "echo ok"
    code, out, err = run(command)
    if out:
        print(out, end="")
    if err:
        print("[stderr] " + err, end="")
    print(f"[exit {code}]")
