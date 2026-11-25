"""Build an offline, printable HTML guide from the maintained project Markdown."""
from pathlib import Path
import html
import re

ROOT = Path(__file__).resolve().parent
source = ROOT / '慕安CRM系统功能与使用说明.md'
target = source.with_suffix('.html')
text = source.read_text(encoding='utf-8')

def inline(value):
    codes = []
    def keep(match):
        codes.append('<code>' + html.escape(match.group(1)) + '</code>')
        return f'\x00{len(codes)-1}\x00'
    value = re.sub(r'`([^`]+)`', keep, value)
    value = html.escape(value)
    value = re.sub(r'\*\*(.+?)\*\*', r'<strong>\1</strong>', value)
    return re.sub(r'\x00(\d+)\x00', lambda m: codes[int(m[1])], value)

lines = text.splitlines()
body, toc = [], []
i = 0
while i < len(lines):
    line = lines[i]
    if not line.strip():
        i += 1
        continue
    if line.startswith('```'):
        language, code = line[3:].strip(), []
        i += 1
        while i < len(lines) and not lines[i].startswith('```'):
            code.append(lines[i])
            i += 1
        body.append('<pre data-language="' + html.escape(language) + '"><code>' + html.escape('\n'.join(code)) + '</code></pre>')
        i += 1
        continue
    match = re.match(r'^(#{1,3}) (.+)', line)
    if match:
        level, title = len(match[1]), match[2]
        key = 'section-' + str(len(toc))
        if level >= 2:
            toc.append((level, key, title))
        else:
            key = 'top'
        body.append(f'<h{level} id="{key}">{inline(title)}</h{level}>')
        i += 1
        continue
    if line.startswith('|') and i+1 < len(lines) and re.match(r'^\|[\s:|\-]+$', lines[i+1]):
        rows = [line]
        i += 2
        while i < len(lines) and lines[i].startswith('|'):
            rows.append(lines[i])
            i += 1
        def cells(row, tag):
            return ''.join(f'<{tag}>{inline(c.strip())}</{tag}>' for c in row.strip().strip('|').split('|'))
        body.append('<div class="table-wrap"><table><thead><tr>' + cells(rows[0], 'th') + '</tr></thead><tbody>' + ''.join('<tr>' + cells(r, 'td') + '</tr>' for r in rows[1:]) + '</tbody></table></div>')
        continue
    if re.match(r'^\d+\. ', line):
        items = []
        while i < len(lines) and re.match(r'^\d+\. ', lines[i]):
            items.append('<li>' + inline(re.sub(r'^\d+\. ', '', lines[i])) + '</li>')
            i += 1
        body.append('<ol>' + ''.join(items) + '</ol>')
        continue
    paragraph = [line.strip()]
    i += 1
    while i < len(lines) and lines[i].strip() and not re.match(r'^(#|\||```|\d+\. )', lines[i]):
        paragraph.append(lines[i].strip())
        i += 1
    cls = ' class="metadata"' if paragraph[0].startswith('版本 1.0') else ''
    body.append('<p' + cls + '>' + inline(' '.join(paragraph)) + '</p>')

navigation = ''.join(f'<a class="level-{level}" href="#{key}">{html.escape(title)}</a>' for level, key, title in toc)
page = '''<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>慕安CRM系统功能与使用说明</title>
<style>
:root{--ink:#202834;--muted:#66717f;--line:#dfe5eb;--accent:#265d8a}
*{box-sizing:border-box}html{scroll-behavior:smooth;scroll-padding-top:24px}
body{margin:0;background:#f2f5f8;color:var(--ink);font:15px/1.9 "Microsoft YaHei","PingFang SC","Noto Sans CJK SC",sans-serif}
.toolbar{background:#fff;border-bottom:1px solid var(--line);padding:12px 28px;display:flex;align-items:center;justify-content:space-between;gap:12px}
.toolbar span{font-size:13px;color:var(--muted)}button{border:1px solid #ccd5df;background:#fff;padding:8px 16px;border-radius:6px;color:var(--ink);cursor:pointer;font:inherit;font-size:13px}
button:hover{background:#eff4f8}.layout{max-width:1420px;margin:30px auto;display:grid;grid-template-columns:264px minmax(0,1fr);gap:24px;padding:0 24px}
aside{position:sticky;top:18px;height:calc(100vh - 36px);overflow-y:auto;background:#fff;border:1px solid var(--line);border-radius:8px;padding:20px 14px}
aside h2{font-size:16px;margin:0 8px 12px;color:#000}aside input{width:100%;border:1px solid var(--line);border-radius:5px;padding:9px;font:inherit;font-size:12px;margin-bottom:12px}
nav a{display:block;font-size:12px;line-height:1.6;padding:7px 9px;text-decoration:none;color:#455465;border-radius:4px;overflow-wrap:anywhere}nav a[hidden]{display:none}nav a:hover,nav a.current{background:#eaf2fa;color:var(--accent)}nav .level-3{padding-left:22px;font-size:11px;color:#728093}
main{background:#fff;border:1px solid var(--line);border-radius:8px;padding:44px 50px 60px;min-width:0}
h1,h2,h3{color:#000;font-weight:650;line-height:1.5;break-after:avoid}h1{font-size:30px;margin:0 0 14px;letter-spacing:.2px}h2{font-size:23px;margin:44px 0 18px}h3{font-size:17px;margin:28px 0 12px}p{margin:12px 0;text-align:justify;overflow-wrap:anywhere}.metadata{font-size:12px;color:var(--muted);line-height:1.9;margin-bottom:24px}
.table-wrap{width:100%;overflow-x:auto;margin:18px 0}table{border-collapse:collapse;width:100%;font-size:13px;line-height:1.8;table-layout:fixed}th,td{border:1px solid var(--line);padding:10px 12px;text-align:left;vertical-align:top;overflow-wrap:anywhere}th{background:#edf2f7;color:#000;font-weight:650}tr:nth-child(even) td{background:#fafbfd}table th:first-child{width:24%}table th:last-child{width:auto}
code{font-family:Consolas,"Microsoft YaHei",monospace;font-size:.9em;color:#254a68;background:#f1f5f8;padding:1px 4px;border-radius:3px;overflow-wrap:anywhere}pre{margin:18px 0;background:#f5f7fa;border:1px solid var(--line);border-radius:6px;padding:18px;white-space:pre-wrap;overflow-wrap:anywhere;line-height:1.9;font-size:13px}pre code{padding:0;background:none;color:#243c52}ol{padding-left:24px}li{padding:4px 0 4px 4px;overflow-wrap:anywhere}.foot{margin-top:40px;color:var(--muted);font-size:12px}
@media(max-width:1050px){.layout{grid-template-columns:210px minmax(0,1fr);padding:0 12px;gap:14px}main{padding:30px 28px}h1{font-size:26px}}
@media(max-width:760px){.layout{display:block;margin:16px auto}aside{position:static;height:auto;max-height:260px;margin-bottom:16px}main{padding:24px 20px}h1{font-size:24px}h2{font-size:21px}table{font-size:12px}.toolbar{padding:12px;flex-wrap:wrap}}
@page{size:A4;margin:18mm 17mm}
@media print{html{scroll-behavior:auto}body{background:#fff;color:#000;font-size:10.5pt;line-height:1.7}.toolbar,aside{display:none!important}.layout{display:block;margin:0;padding:0;max-width:none}main{border:0;border-radius:0;margin:0;padding:0}h1{font-size:23pt}h2{font-size:16pt;margin:22pt 0 11pt}h3{font-size:12pt;margin:15pt 0 8pt}p{orphans:3;widows:3;margin:7pt 0}.metadata{font-size:9pt}.table-wrap{overflow:visible;margin:10pt 0}table{font-size:9pt;line-height:1.6}th,td{padding:6pt 7pt;border-color:#bbc4ce}thead{display:table-header-group}tr{break-inside:avoid}code{color:#000;background:none}pre{font-size:9pt;padding:10pt;break-inside:avoid;border-color:#bbc4ce}.foot{font-size:8pt}}
</style></head><body>
<header class="toolbar"><span>项目说明书　适用截至060号迁移的当前实现</span><div><button onclick="window.print()">打印或保存为PDF</button> <button onclick="window.scrollTo({top:0,behavior:'smooth'})">返回顶部</button></div></header>
<div class="layout"><aside><h2>内容导航</h2><input aria-label="搜索章节" placeholder="搜索章节名称" oninput="filterSections(this.value)"><nav>__NAV__</nav></aside>
<main>__BODY__<p class="foot">慕安CRM系统功能与使用说明　2026年11月24日</p></main></div>
<script>
function filterSections(value){document.querySelectorAll('nav a').forEach(a=>a.hidden=!a.textContent.includes(value.trim()))}
const observer=new IntersectionObserver(entries=>{entries.forEach(entry=>{if(entry.isIntersecting){document.querySelectorAll('nav a').forEach(a=>a.classList.toggle('current',a.hash==='#'+entry.target.id))}})},{rootMargin:'0px 0px -65% 0px'});document.querySelectorAll('main h2,main h3').forEach(h=>observer.observe(h));
</script></body></html>'''.replace('__NAV__', navigation).replace('__BODY__', '\n'.join(body))
target.write_text(page, encoding='utf-8')
assert page.count('<table>') == page.count('</table>')
assert '```' not in '\n'.join(body)
assert len({key for _,key,_ in toc}) == len(toc)
print(f'Built {target.name}: {len(text)} source characters, {len(toc)} section anchors, {page.count("<table>")} tables')
