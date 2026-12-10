#!/usr/bin/env python3
"""Calls every REST endpoint on a running backend and removes what it creates.

Signs in with ADMIN_USERNAME / ADMIN_PASSWORD from the environment or backend/.env.

Usage: python3 scripts/smoke-test.py [base-url]
"""
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request
import uuid
from http.cookiejar import CookieJar
from pathlib import Path

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
RUN = "SMOKE-" + uuid.uuid4().hex[:6].upper()
results = []


cookies = CookieJar()
opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cookies))


def credential(name):
    env_file = Path(__file__).resolve().parent.parent / "backend" / ".env"
    lines = env_file.read_text().splitlines() if env_file.exists() else []
    stored = dict(line.split("=", 1) for line in lines if "=" in line and not line.startswith("#"))
    value = os.environ.get(name) or stored.get(name, "").strip()
    if not value:
        sys.exit(f"{name} is not set in the environment or backend/.env")
    return value


def call(method, path, expected, body=None, form=None):
    headers = {"Content-Type": "application/x-www-form-urlencoded" if form else "application/json"}
    token = next((c.value for c in cookies if c.name == "XSRF-TOKEN"), None)
    if token:
        headers["X-XSRF-TOKEN"] = token
    data = urllib.parse.urlencode(form).encode() if form else None if body is None else json.dumps(body).encode()
    request = urllib.request.Request(BASE + path, method=method, data=data, headers=headers)
    try:
        with opener.open(request, timeout=20) as response:
            status, raw = response.status, response.read()
    except urllib.error.HTTPError as error:
        status, raw = error.code, error.read()
    ok = status == expected
    results.append(ok)
    print(f"{'PASS' if ok else 'FAIL'}  {status}  {method:6} {path}")
    if not ok:
        print("      expected", expected, raw[:300].decode(errors="replace"))
    return json.loads(raw) if raw else None


def check(label, condition):
    results.append(bool(condition))
    print(f"{'PASS' if condition else 'FAIL'}       {label}")


created = []
try:
    call("GET", "/api/items", 401)
    call("POST", "/api/auth/login", 204,
         form={"username": credential("ADMIN_USERNAME"), "password": credential("ADMIN_PASSWORD")})
    call("GET", "/api/auth/me", 200)
    for kind in ["countries", "states", "cities", "branches", "users", "categories", "sub-categories",
                 "manufacturers", "colours", "units", "customer-types", "supplier-types", "consignees"]:
        call("GET", f"/api/lookups/{kind}", 200)
    unit = call("GET", "/api/lookups/units", 200)[0]
    call("POST", "/api/lookups/units", 409, {"name": unit["name"]})

    ids = {}
    for kind, code, name in [("customers", "custCode", "custName"), ("suppliers", "suppCode", "suppName")]:
        record = call("POST", f"/api/{kind}", 201, {code: f"{RUN}-{kind}", name: "Smoke"})
        ids[kind] = record["id"]
        created.append(f"/api/{kind}/{record['id']}")
        call("GET", f"/api/{kind}/{record['id']}", 200)
        call("GET", f"/api/{kind}/options", 200)
        found = call("GET", f"/api/{kind}?q={RUN}", 200)
        check(f"{kind} search finds the new record", found["totalElements"] == 1)
        call("PUT", f"/api/{kind}/{record['id']}", 200, {"version": record["version"], code: f"{RUN}-{kind}", name: "Smoke updated"})
        call("POST", f"/api/{kind}", 409, {code: f"{RUN}-{kind}", name: "Duplicate"})
        call("POST", f"/api/{kind}", 400, {name: "No code"})

    body = {"itemCode": f"{RUN}-ITEM", "itemName": "Smoke item", "unitId": unit["id"], "gstRate": 18,
            "customerIds": [ids["customers"]], "supplierIds": [ids["suppliers"]]}
    item = call("POST", "/api/items", 201, body)
    created.insert(0, f"/api/items/{item['id']}")
    check("item has both mappings", len(item["customers"]) == 1 and len(item["suppliers"]) == 1)
    check("unit name copied to uom", item["uom"] == unit["name"])
    call("GET", f"/api/items/{item['id']}", 200)
    call("GET", "/api/items/options", 200)
    call("GET", f"/api/items?q={RUN}&page=0&size=5", 200)
    call("PUT", f"/api/items/{item['id']}", 200, {**body, "version": item["version"], "itemName": "Smoke item updated"})
    call("PUT", f"/api/items/{item['id']}", 409, {**body, "version": item["version"], "itemName": "Stale"})
    call("POST", "/api/items", 409, body)

    for kind, key in [("customers", "customerId"), ("suppliers", "supplierId")]:
        pair = {"itemId": item["id"], key: ids[kind]}
        listed = call("GET", f"/api/mappings/{kind}?itemId={item['id']}", 200)
        check(f"{kind} mapping listed", listed["totalElements"] == 1)
        call("POST", f"/api/mappings/{kind}", 409, pair)
        call("DELETE", f"/api/mappings/{kind}/{listed['content'][0]['id']}", 204)
        mapping = call("POST", f"/api/mappings/{kind}", 201, pair)
        found = call("GET", f"/api/mappings/{kind}?{key}={ids[kind]}&q={RUN}", 200)
        check(f"{kind} mapping search", [m["id"] for m in found["content"]] == [mapping["id"]])
        call("DELETE", f"/api/{kind}/{ids[kind]}", 409)

    summary = call("GET", "/api/dashboard/summary", 200)
    check("dashboard counts include the new records",
          min(summary[k] for k in ["items", "customers", "suppliers", "customerMappings", "supplierMappings"]) >= 1)
    call("GET", "/v3/api-docs", 200)
finally:
    for path in created:
        call("DELETE", path, 204)

print(f"\n{sum(results)}/{len(results)} checks passed")
sys.exit(0 if all(results) else 1)
