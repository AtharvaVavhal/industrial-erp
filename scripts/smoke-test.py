#!/usr/bin/env python3
"""Calls every REST endpoint on a running backend and removes what it creates.

Usage: python3 scripts/smoke-test.py [base-url]
"""
import json
import sys
import urllib.error
import urllib.request
import uuid

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
RUN = "SMOKE-" + uuid.uuid4().hex[:6].upper()
results = []


def call(method, path, expected, body=None):
    request = urllib.request.Request(
        BASE + path, method=method,
        data=None if body is None else json.dumps(body).encode(),
        headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(request, timeout=20) as response:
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
        call("PUT", f"/api/{kind}/{record['id']}", 200, {code: f"{RUN}-{kind}", name: "Smoke updated"})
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
    call("PUT", f"/api/items/{item['id']}", 200, {**body, "itemName": "Smoke item updated"})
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
