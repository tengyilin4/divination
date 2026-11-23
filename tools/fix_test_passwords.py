"""把测试用例里的弱密码改为符合强度要求（8位+字母+数字）。"""
import glob

OLD1 = '"password": "123456"'
NEW1 = '"password": "test123456"'
OLD2 = '"password": "654321"'
NEW2 = '"password": "test654321"'

for path in glob.glob(r"D:/桌面/占卜/backend/tests/*.py"):
    with open(path, encoding="utf-8") as f:
        text = f.read()
    new = text.replace(OLD1, NEW1).replace(OLD2, NEW2)
    if new != text:
        with open(path, "w", encoding="utf-8") as f:
            f.write(new)
        print("已更新", path)
