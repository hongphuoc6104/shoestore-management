#!/usr/bin/env python3
"""Generator for BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.docx / .pdf

Run:  bash docs/report/build.sh      (or: python3 docs/report/build_report.py)
Steps: measure_facts.py -> facts.json ; build raw docx with python-docx ; LibreOffice
updates TOC / list of tables / list of figures and exports the final docx + pdf.
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, HERE)

from docxlib import Report  # noqa: E402

FACTS_PATH = os.path.join(HERE, "facts.json")


class Facts(dict):
    """Missing facts render as ⟨key⟩ so the final check can find them."""
    def __missing__(self, key):
        return f"⟨{key}⟩"


def load_facts():
    with open(FACTS_PATH, encoding="utf-8") as fh:
        return Facts(json.load(fh))


def img(*parts):
    return os.path.join(ROOT, *parts)


def build(out_path):
    F = load_facts()
    r = Report()
    import content_front
    import content_ch1_3
    import content_ch4
    import content_ch5_6
    content_front.build(r, F)
    content_ch1_3.build(r, F, img)
    content_ch4.build(r, F, img)
    content_ch5_6.build(r, F, img)
    r.save(out_path)
    if r.missing:
        print("MISSING IMAGES:", *r.missing, sep="\n  ")
    print(f"tables={len(r.tables)} figures={len(r.figures)}")
    rel_missing = [os.path.relpath(str(m), ROOT) for m in r.missing]
    with open(os.path.join(HERE, "build", "captions.json"), "w", encoding="utf-8") as fh:
        json.dump({"tables": r.tables, "figures": r.figures, "missing": rel_missing}, fh, ensure_ascii=False, indent=1)


if __name__ == "__main__":
    os.makedirs(os.path.join(HERE, "build"), exist_ok=True)
    build(sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "build", "raw.docx"))
