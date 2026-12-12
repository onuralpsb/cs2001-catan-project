#!/usr/bin/env python3
"""Builds the technical report.

    python3 docs/report/build_report.py

1. Reads report-template.html (the editable source of the report).
2. Inserts the test-case tables from docs/test-cases.md as Appendix A.
3. Writes report.html and prints it to Hearthland-Report.pdf with headless Google Chrome.
"""
import html
import pathlib
import re
import shutil
import subprocess
import sys

HERE = pathlib.Path(__file__).resolve().parent
DOCS = HERE.parent

CHROME_CANDIDATES = [
    "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
    "google-chrome", "google-chrome-stable", "chromium", "chromium-browser",
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
]


def inline(text: str) -> str:
    """Minimal Markdown inline formatting: code, bold, links. HTML entities in the source are kept."""
    parts = re.split(r"(`[^`]*`)", text)
    out = []
    for part in parts:
        if part.startswith("`") and part.endswith("`") and len(part) >= 2:
            out.append("<code>" + html.escape(part[1:-1]) + "</code>")
            continue
        part = part.replace("<", "&lt;").replace(">", "&gt;")
        part = re.sub(r"&amp;(lt|gt);", r"&\1;", part.replace("&", "&amp;"))
        part = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", part)
        part = re.sub(r"\[([^\]]+)\]\([^)]+\)", r"\1", part)
        out.append(part)
    return "".join(out)


def split_row(line: str) -> list[str]:
    cells, current, in_code = [], "", False
    for ch in line.strip().strip("|"):
        if ch == "`":
            in_code = not in_code
        if ch == "|" and not in_code:
            cells.append(current.strip())
            current = ""
        else:
            current += ch
    cells.append(current.strip())
    return cells


def test_appendix(markdown: str) -> str:
    html_parts = []
    lines = markdown.splitlines()
    i = 0
    while i < len(lines):
        line = lines[i]
        if line.startswith("## "):
            html_parts.append("<h3>" + inline(line[3:]) + "</h3>")
        elif line.startswith("|") and i + 1 < len(lines) and re.match(r"^\|[\s:|-]+\|$", lines[i + 1].strip()):
            header = split_row(line)
            rows = []
            i += 2
            while i < len(lines) and lines[i].startswith("|"):
                rows.append(split_row(lines[i]))
                i += 1
            table = ["<table><tr>" + "".join("<th>" + inline(h) + "</th>" for h in header) + "</tr>"]
            for r in rows:
                table.append("<tr>" + "".join("<td>" + inline(c) + "</td>" for c in r) + "</tr>")
            table.append("</table>")
            html_parts.append("\n".join(table))
            continue
        elif line.startswith("**Total:**"):
            html_parts.append("<p>" + inline(line) + " " + inline(lines[i + 1] if i + 1 < len(lines) else "") + "</p>")
        i += 1
    return "\n".join(html_parts)


def find_chrome() -> str:
    for c in CHROME_CANDIDATES:
        if pathlib.Path(c).exists() or shutil.which(c):
            return c
    sys.exit("Google Chrome/Chromium not found: open report.html in a browser and print it to PDF instead.")


def main() -> None:
    template = (HERE / "report-template.html").read_text(encoding="utf-8")
    tests = (DOCS / "test-cases.md").read_text(encoding="utf-8")
    # only the case tables (sections A-D), not the introduction
    tests = tests[tests.index("## A."):]
    report = template.replace("<!--TEST_APPENDIX-->", test_appendix(tests))
    out_html = HERE / "report.html"
    out_html.write_text(report, encoding="utf-8")
    pdf = HERE / "Hearthland-Report.pdf"
    subprocess.run([find_chrome(), "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                    "--print-to-pdf=" + str(pdf), out_html.as_uri()], check=True,
                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    print("Wrote", out_html.relative_to(DOCS.parent), "and", pdf.relative_to(DOCS.parent))


if __name__ == "__main__":
    main()
