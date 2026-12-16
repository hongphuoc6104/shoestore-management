#!/usr/bin/env bash
# Collects measured facts after a build (run from project root, after ./mvnw clean package).
set -u
cd "$(dirname "$0")/../.."
echo "## Tests per class (surefire)"
python3 - <<'PY'
import glob, xml.etree.ElementTree as ET
tot=[0,0,0,0]
for f in sorted(glob.glob('target/surefire-reports/TEST-*.xml')):
    r=ET.parse(f).getroot()
    t,fl,e,s=(int(r.get(k,0)) for k in ('tests','failures','errors','skipped'))
    tot=[a+b for a,b in zip(tot,(t,fl,e,s))]
    print(f"| {r.get('name')} | {t} | {fl} | {e} | {s} | {r.get('time')} |")
print(f"| TOTAL | {tot[0]} | {tot[1]} | {tot[2]} | {tot[3]} | |")
PY
echo "## LOC"
echo "main java files: $(find src/main/java -name '*.java' | wc -l), lines: $(find src/main/java -name '*.java' -print0 | xargs -0 cat | wc -l)"
echo "test java files: $(find src/test/java -name '*.java' | wc -l), lines: $(find src/test/java -name '*.java' -print0 | xargs -0 cat | wc -l)"
for p in config dao model service ui ui/panel ui/dialog ui/component util; do
  d=src/main/java/com/shoestore/$p; [ -d "$d" ] && echo "pkg $p: $(find "$d" -maxdepth 1 -name '*.java' | wc -l) classes"
done
echo "## DB"
python3 - <<'PY'
import sqlite3, os
if os.path.exists('shoestore.db'):
    c=sqlite3.connect('shoestore.db')
    tabs=[r[0] for r in c.execute("select name from sqlite_master where type='table' and name not like 'sqlite_%' order by name")]
    print('tables:',len(tabs))
    for t in tabs: print(f"| {t} | {c.execute(f'select count(*) from \"{t}\"').fetchone()[0]} |")
    print('indexes:',c.execute("select count(*) from sqlite_master where type='index' and name not like 'sqlite_%'").fetchone()[0])
PY
