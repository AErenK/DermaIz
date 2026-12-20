#!/usr/bin/env python3
import json
import re
import urllib.request
import urllib.error
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
SUPABASE_KT = ROOT / "shared/src/commonMain/kotlin/com/dermaiz/app/network/SupabaseClient.kt"

text = SUPABASE_KT.read_text(encoding="utf-8")
url_m = re.search(r'SUPABASE_URL\s*=\s*"([^"]+)"', text)
key_m = re.search(r'SUPABASE_KEY\s*=\s*"([^"]+)"', text)
if not url_m or not key_m:
    raise SystemExit("SupabaseClient.kt içinden URL veya KEY okunamadı.")

base_url = url_m.group(1).rstrip("/")
api_key = key_m.group(1)

ACCOUNTS = [
    {
        "email": "maestro.hasta@dermaiz.test",
        "password": "DermaIz2026!",
        "email_confirm": True,
        "user_metadata": {
            "role": "patient",
            "city": "Konya",
            "full_name": "Maestro Hasta",
            "age": "24",
            "gender": "Belirtmek istemiyorum",
        },
    },
    {
        "email": "maestro.hekim@dermaiz.test",
        "password": "DermaIz2026!",
        "email_confirm": True,
        "user_metadata": {
            "role": "doctor",
            "city": "Konya",
            "full_name": "Uzm. Dr. Maestro Hekim",
            "hospital_name": "Konya Şehir Hastanesi",
            "specialty": "Dermatoloji",
            "license_no": "123456",
        },
    },
]

def create_or_update_account(acc):
    headers = {
        "apikey": api_key,
        "Authorization": f"Bearer {api_key}",
        "Content-Type": "application/json",
    }
    data = json.dumps(acc).encode("utf-8")
    req = urllib.request.Request(f"{base_url}/auth/v1/admin/users", data=data, headers=headers, method="POST")
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            body = json.loads(resp.read().decode("utf-8"))
            print(f"OLUŞTURULDU: {acc['email']} (rol: {acc['user_metadata']['role']}, id: {body.get('id', '?')[:8]}...)")
            return body.get("id")
    except urllib.error.HTTPError as e:
        err_body = e.read().decode("utf-8", errors="ignore")
        if "already been registered" in err_body.lower() or "already exists" in err_body.lower() or e.code == 422:
            print(f"ZATEN VAR: {acc['email']} (rol: {acc['user_metadata']['role']})")
            return None
        print(f"HATA ({e.code}) {acc['email']}: {err_body}")
        return None

if __name__ == "__main__":
    for account in ACCOUNTS:
        uid = create_or_update_account(account)
        if uid and account["user_metadata"]["role"] == "doctor":
            headers = {
                "apikey": api_key,
                "Authorization": f"Bearer {api_key}",
                "Content-Type": "application/json",
                "Prefer": "resolution=merge-duplicates",
            }
            doc_row = {
                "user_id": uid,
                "full_name": account["user_metadata"]["full_name"],
                "hospital_name": account["user_metadata"]["hospital_name"],
                "city": account["user_metadata"]["city"],
                "specialty": account["user_metadata"]["specialty"],
            }
            req = urllib.request.Request(
                f"{base_url}/rest/v1/doctors",
                data=json.dumps(doc_row).encode("utf-8"),
                headers=headers,
                method="POST",
            )
            try:
                with urllib.request.urlopen(req, timeout=20):
                    print("Hekim profili doctors tablosuna eklendi.")
            except Exception as exc:
                print(f"Not: doctors tablosu güncellemesi atlandı ({exc})")
