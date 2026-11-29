"""픽업 플래너 계정 연동 도우미 (실험적, 비공식).

명일방주 게임 계정에 로그인해 보유 재화만 읽어 돌려준다. 픽업 플래너(Java)가 이 도우미를 HTTP 로 부른다.
게임 서버와의 통신은 ArkPRTS(https://github.com/thesadru/ArkPRTS, GPL-3.0) 라이브러리가 한다.
이 폴더의 코드는 ArkPRTS 를 쓰므로 GPL-3.0 을 따른다(LICENSE-NOTICE.md 참고).

- 127.0.0.1 에서만 연다. 밖에서 부를 수 없다.
- 이메일과 인증 코드는 요청을 처리하는 동안 메모리에서만 쓰고 저장하거나 로그에 남기지 않는다(Sec-006).
- 게임 회사가 공식으로 제공하는 방법이 아니어서 언제든 막힐 수 있고, 계정 제재 위험이 있다.

실행: pip install arkprts  →  python app.py   (포트: 환경 변수 LINK_HELPER_PORT, 기본 8765)

POST /send-code  {"server": "kr", "email": "..."}               → {"ok": true}
POST /sync       {"server": "kr", "email": "...", "code": "..."} → {"ok": true, "items": {"4002": 10, ...}}
GET  /health                                                     → {"ok": true, "arkprts": "버전"}
"""

from __future__ import annotations

import asyncio
import json
import os
import re
import sys
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

try:
    import arkprts  # type: ignore
    ARKPRTS_ERROR = None
except Exception as e:  # noqa: BLE001 - 설치되지 않았을 때 이유를 그대로 알려 준다
    arkprts = None
    ARKPRTS_ERROR = f"{type(e).__name__}: {e}"

HOST = "127.0.0.1"
PORT = int(os.environ.get("LINK_HELPER_PORT", "8765"))
SERVERS = {"kr", "en", "jp"}  # 이메일 인증 코드 로그인이 되는 서버
EMAIL = re.compile(r"^[^@\s]{1,64}@[^@\s]{1,255}$")
CODE = re.compile(r"^[0-9A-Za-z]{4,12}$")
MAX_BODY = 4096

DEBUG = os.environ.get("LINK_HELPER_DEBUG") == "1" or "--debug" in sys.argv

# 아이템 수량은 세 곳에 나뉘어 있어 모두 더한다(currency.external_id 와 맞춘다).
#  - user.status      : 기한 없는 재화 (아래 표의 칸)
#  - user.inventory   : 아이템 ID → 수량
#  - user.consumable  : 기한 있는 아이템 ID → {인스턴스: {"ts": 만료 시각(-1 은 없음), "count": 수량}}
# 2026-11-30 실제 계정 확인: 합성옥(diamondShard)은 맞음, 헤드헌팅권은 status 만 읽어 기한 있는 것이 빠졌음.
STATUS_ITEMS = {
    "4003": ("diamondShard",),
    "7003": ("gachaTicket",),
    "7004": ("tenGachaTicket",),
}
# 오리지늄: 한국 서버는 유료(payDiamond)와 무료(freeDiamond)를 나눠 두므로 더한다(2026-11-30 진단으로 확인).
# 두 칸이 없는 서버는 플랫폼별 칸(androidDiamond, iosDiamond) 중 큰 값을 쓴다.
ORIGINIUM_SUM_FIELDS = ("payDiamond", "freeDiamond")
ORIGINIUM_PLATFORM_FIELDS = ("androidDiamond", "iosDiamond")


async def send_code(server: str, email: str) -> None:
    auth = arkprts.YostarAuth(server)
    try:
        await auth.send_email_code(email)
    finally:
        await auth.network.close()


async def sync(server: str, email: str, code: str) -> dict[str, int]:
    auth = arkprts.YostarAuth(server)
    try:
        channel_uid, token = await auth.get_token_from_email_code(email, code)
        await auth.login_with_token(channel_uid, token)
        client = arkprts.Client(auth=auth, assets=False)
        data = await client.get_raw_data()
    finally:
        await auth.network.close()

    user = (data or {}).get("user") or {}
    if DEBUG:
        print_diagnosis(user)
    return collect_items(user, time.time())


def collect_items(user: dict, now: float) -> dict[str, int]:
    """status, inventory, consumable 의 수량을 아이템 ID 별로 더한다."""
    status = user.get("status") or {}
    items: dict[str, int] = {}

    def add(item_id: str, count: object) -> None:
        if isinstance(count, int) and not isinstance(count, bool) and count > 0:
            items[item_id] = items.get(item_id, 0) + count

    for item_id, count in (user.get("inventory") or {}).items():
        add(str(item_id), count)
    for item_id, instances in (user.get("consumable") or {}).items():
        for inst in (instances or {}).values() if isinstance(instances, dict) else []:
            ts = inst.get("ts", -1) if isinstance(inst, dict) else -1
            if isinstance(ts, int) and (ts == -1 or ts > now):  # 만료된 것은 빼다
                add(str(item_id), inst.get("count"))
    for item_id, fields in STATUS_ITEMS.items():
        for f in fields:
            add(item_id, status.get(f))
    if "4002" not in items:
        paid_free = [status.get(f) for f in ORIGINIUM_SUM_FIELDS if isinstance(status.get(f), int)]
        platform = [status.get(f) for f in ORIGINIUM_PLATFORM_FIELDS if isinstance(status.get(f), int)]
        if paid_free:
            items["4002"] = sum(paid_free)
        elif platform:
            items["4002"] = max(platform)
    # 칸을 찾은 재화만 돌려준다. 못 찾은 재화를 0 으로 채우면 실제로 0 개인 것처럼 보이기 때문이다.
    return items


def print_diagnosis(user: dict) -> None:
    """재화 칸을 찾기 위한 진단. 재화로 보이는 칸의 이름과 수량만 찍는다(이메일·코드·토큰은 찍지 않는다)."""
    status = user.get("status") or {}
    keys = re.compile(r"diamond|gacha|ticket|shard|originium", re.IGNORECASE)
    print("[진단] status:", {k: v for k, v in status.items() if keys.search(k) and isinstance(v, int)})
    inventory = user.get("inventory") or {}
    print("[진단] inventory(4xxx, 7xxx):", {k: v for k, v in inventory.items() if str(k)[:1] in "47" and len(str(k)) == 4})
    for item_id, instances in (user.get("consumable") or {}).items():
        if isinstance(instances, dict):
            print(f"[진단] consumable {item_id}:", [(i.get("count"), i.get("ts")) for i in instances.values() if isinstance(i, dict)])
    print("[진단] user 의 칸들:", sorted(user.keys()))


class Handler(BaseHTTPRequestHandler):
    server_version = "PickupPlannerLinkHelper"

    def log_message(self, format: str, *args: object) -> None:  # noqa: A002
        # 요청 본문(이메일, 코드)은 남기지 않는다. 경로와 결과 코드만 남긴다.
        print(f"{self.command} {self.path.split('?')[0]} {args[1] if len(args) > 1 else ''}")

    def _send(self, status: int, body: dict[str, object]) -> None:
        raw = json.dumps(body, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self) -> None:  # noqa: N802
        if self.path == "/health":
            if arkprts is None:
                self._send(500, {"ok": False, "error": "ArkPRTS 가 설치되지 않았습니다: " + str(ARKPRTS_ERROR)})
            else:
                self._send(200, {"ok": True, "arkprts": getattr(arkprts, "__version__", "?")})
            return
        self._send(404, {"ok": False, "error": "없는 주소입니다."})

    def do_POST(self) -> None:  # noqa: N802
        if arkprts is None:
            self._send(500, {"ok": False, "error": "ArkPRTS 가 설치되지 않았습니다. pip install arkprts"})
            return
        length = int(self.headers.get("Content-Length") or 0)
        if length <= 0 or length > MAX_BODY:
            self._send(400, {"ok": False, "error": "요청이 올바르지 않습니다."})
            return
        try:
            body = json.loads(self.rfile.read(length).decode("utf-8"))
        except (ValueError, UnicodeDecodeError):
            self._send(400, {"ok": False, "error": "요청이 올바르지 않습니다."})
            return
        server = str(body.get("server", ""))
        email = str(body.get("email", "")).strip()
        if server not in SERVERS or not EMAIL.match(email):
            self._send(400, {"ok": False, "error": "서버나 이메일 형식이 올바르지 않습니다."})
            return
        try:
            if self.path == "/send-code":
                asyncio.run(send_code(server, email))
                self._send(200, {"ok": True})
            elif self.path == "/sync":
                code = str(body.get("code", "")).strip()
                if not CODE.match(code):
                    self._send(400, {"ok": False, "error": "인증 코드 형식이 올바르지 않습니다."})
                    return
                self._send(200, {"ok": True, "items": asyncio.run(sync(server, email, code))})
            else:
                self._send(404, {"ok": False, "error": "없는 주소입니다."})
        except Exception as e:  # noqa: BLE001 - 게임 서버 오류를 그대로 알리되 입력값은 넣지 않는다
            self._send(502, {"ok": False, "error": f"게임 서버 요청이 실패했습니다({type(e).__name__})."})


if __name__ == "__main__":
    print(f"계정 연동 도우미: http://{HOST}:{PORT}  (ArkPRTS {'없음: ' + str(ARKPRTS_ERROR) if arkprts is None else '사용'}){'  [진단 출력 켜짐]' if DEBUG else ''}")
    ThreadingHTTPServer((HOST, PORT), Handler).serve_forever()
