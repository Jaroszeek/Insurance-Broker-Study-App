"""Render a simple Markdown report to PDF with PyMuPDF Story (IBM Plex Sans, Polish characters).

Usage: md2pdf.py <in.md> <out.pdf>
Supports: # headings, paragraphs, '- ' lists, '|' tables, **bold**, `code`, [text](url), > quotes.
"""
import html
import re
import sys

import pymupdf

FONT_DIR = "app/src/main/res/font"


def inline(t):
    t = html.escape(t, quote=False)
    t = re.sub(r"\[([^\]]+)\]\(([^)]+)\)", r'<a href="\2">\1</a>', t)
    t = re.sub(r"\*\*(.+?)\*\*", r"<b>\1</b>", t)
    t = re.sub(r"`([^`]+)`", r"<code>\1</code>", t)
    return t


def md_to_html(md):
    out, lines, i = [], md.splitlines(), 0
    while i < len(lines):
        l = lines[i]
        if not l.strip():
            i += 1
        elif m := re.match(r"(#{1,4}) (.*)", l):
            n = len(m.group(1))
            out.append(f"<h{n}>{inline(m.group(2))}</h{n}>"); i += 1
        elif l.startswith("|"):
            rows = []
            while i < len(lines) and lines[i].startswith("|"):
                cells = [c.strip() for c in lines[i].strip().strip("|").split("|")]
                if not all(re.fullmatch(r":?-+:?", c) for c in cells):
                    rows.append(cells)
                i += 1
            body = "".join("<tr>" + "".join(f"<{'th' if r == 0 else 'td'}>{inline(c)}</{'th' if r == 0 else 'td'}>" for c in row) + "</tr>"
                           for r, row in enumerate(rows))
            out.append(f"<table>{body}</table>")
        elif re.match(r"\s*([-*]|\d+\.) ", l):
            items = []
            while i < len(lines) and re.match(r"\s*([-*]|\d+\.) ", lines[i]):
                items.append(re.sub(r"\s*([-*]|\d+\.) ", "", lines[i], count=1)); i += 1
                while i < len(lines) and lines[i].startswith("  ") and lines[i].strip() and not re.match(r"\s*([-*]|\d+\.) ", lines[i]):
                    items[-1] += " " + lines[i].strip(); i += 1
            out.append("<ul>" + "".join(f"<li>{inline(x)}</li>" for x in items) + "</ul>")
        elif l.startswith(">"):
            q = []
            while i < len(lines) and lines[i].startswith(">"):
                q.append(lines[i].lstrip("> ")); i += 1
            out.append(f"<blockquote>{inline(' '.join(q))}</blockquote>")
        else:
            p = []
            while i < len(lines) and lines[i].strip() and not re.match(r"(#{1,4} |\||>|\s*([-*]|\d+\.) )", lines[i]):
                p.append(lines[i].strip()); i += 1
            out.append(f"<p>{inline(' '.join(p))}</p>")
    return "\n".join(out)


CSS = """
@font-face {font-family: plex; src: url(plex_regular.ttf);}
@font-face {font-family: plex; src: url(plex_bold.ttf); font-weight: bold;}
@font-face {font-family: plex; src: url(plex_italic.ttf); font-style: italic;}
* {font-family: plex; font-size: 10pt; line-height: 1.4;}
h1 {font-size: 20pt; color: #1E3A8A; margin-bottom: 6pt;}
h2 {font-size: 14pt; color: #1E3A8A; margin-top: 14pt;}
h3 {font-size: 11.5pt; margin-top: 10pt;}
p, li {text-align: left;}
code {font-family: plex; color: #334155;}
table {border-collapse: collapse; margin: 6pt 0;}
th, td {border: 0.5pt solid #94A3B8; padding: 3pt 5pt; font-size: 9pt;}
th {background-color: #E2E8F0;}
blockquote {color: #334155; margin-left: 12pt;}
a {color: #1D4ED8;}
"""


def render(md_path, pdf_path):
    body = md_to_html(open(md_path, encoding="utf-8").read())
    story = pymupdf.Story(html=f"<html><body>{body}</body></html>", user_css=CSS, archive=pymupdf.Archive(FONT_DIR))
    writer = pymupdf.DocumentWriter(pdf_path)
    rect, where = pymupdf.paper_rect("a4"), pymupdf.paper_rect("a4") + (50, 50, -50, -50)
    more = True
    while more:
        dev = writer.begin_page(rect)
        more, _ = story.place(where)
        story.draw(dev)
        writer.end_page()
    writer.close()
    doc = pymupdf.open(pdf_path)
    print(pdf_path, "pages:", doc.page_count)


if __name__ == "__main__":
    render(sys.argv[1], sys.argv[2])
