#!/usr/bin/env python3
"""Generates docs/db/erd.mmd (Mermaid) from the Flyway scripts, so the ERD is always
consistent with the real schema (Section 4.3.1). Usage: python3 docs/db/generate_erd.py
Render to PNG with: npx @mermaid-js/mermaid-cli -i docs/db/erd.mmd -o docs/db/erd.png"""
import glob
import re
from pathlib import Path

root = Path(__file__).resolve().parents[2]
sql = "\n".join(Path(f).read_text() for f in sorted(glob.glob(str(root / "backend/src/main/resources/db/migration/V*.sql"))))
sql = re.sub(r"--[^\n]*", "", sql)

tables, relations = {}, []
for m in re.finditer(r"CREATE TABLE (\w+) \((.*?)\n\);", sql, re.S):
    name, body = m.group(1), m.group(2)
    cols, pks = [], set()
    pk = re.search(r"PRIMARY KEY \(([^)]+)\)", body)
    if pk:
        pks = {c.strip() for c in pk.group(1).split(",")}
    for line in body.split("\n"):
        line = line.strip().rstrip(",")
        cm = re.match(r"(\w+)\s+([A-Z]+(?:\(\d+\))?)", line)
        if not cm or cm.group(1) in ("PRIMARY", "FOREIGN", "CHECK", "UNIQUE"):
            continue
        col, typ = cm.group(1), cm.group(2)
        key = "PK" if "PRIMARY KEY" in line or col in pks else ""
        ref = re.search(r"REFERENCES (\w+)", line)
        if ref:
            key = (key + ",FK").strip(",")
            relations.append((ref.group(1), name, col))
        cols.append((typ.replace("(", "_").replace(")", ""), col, key))
    for fk in re.finditer(r"FOREIGN KEY \(([^)]+)\)\s+REFERENCES (\w+)", body):
        relations.append((fk.group(2), name, fk.group(1).replace(" ", "")))
    tables[name] = cols

out = ["erDiagram"]
for parent, child, col in relations:
    out.append(f'    {parent} ||--o{{ {child} : "{col}"')
for name, cols in tables.items():
    out.append(f"    {name} {{")
    out += [f"        {t} {c}{(' ' + k) if k else ''}" for t, c, k in cols]
    out.append("    }")
(root / "docs/db/erd.mmd").write_text("\n".join(out) + "\n")
print(f"{len(tables)} tables, {len(relations)} relations -> docs/db/erd.mmd")
