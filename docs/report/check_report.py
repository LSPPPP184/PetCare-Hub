"""Kiểm chứng liên kết, tên test, số route và phạm vi của tài liệu báo cáo."""
from pathlib import Path
import json
import re
import hashlib
import subprocess

ROOT=Path(__file__).resolve().parents[2]
OUT=ROOT/'docs/report'
errors=[]
links=0
for p in (OUT/'FACTS.md', OUT/'INFO.md'):
    content=p.read_text(encoding='utf-8')
    for target in re.findall(r'\]\(([^)]+)\)',content):
        if re.match(r'https?://',target): continue
        links+=1
        path=(p.parent/target.split('#')[0]).resolve()
        if not path.exists(): errors.append('Liên kết thiếu: '+target)
    for name,method in re.findall(r'\[([^\]]+)\]\([^)]*\)#(\w+)',content):
        paths=list((ROOT/'src/test/java').rglob(name.replace('.java','')+'.java'))
        if paths and not any(re.search(r'\b'+re.escape(method)+r'\s*\(',q.read_text(encoding='utf-8')) for q in paths):
            errors.append('Không có test: '+name+'#'+method)
    for cls,method in re.findall(r'\b(\w+Test)#(\w+)',content):
        paths=list((ROOT/'src/test/java').rglob(cls+'.java'))
        if not paths or not any(re.search(r'\b'+re.escape(method)+r'\s*\(',q.read_text(encoding='utf-8')) for q in paths):
            errors.append('Không có test: '+cls+'#'+method)
    if '\ufffd' in content: errors.append('Ký tự Unicode thay thế: '+p.name)

route_count=sum(len(re.findall(r'@(Get|Post)Mapping\b',p.read_text(encoding='utf-8'))) for p in (ROOT/'src/main/java/com/petcare/controller').glob('*.java'))
routes=json.loads((OUT/'routes.json').read_text(encoding='utf-8'))
if route_count!=len(routes): errors.append('Thiếu mapping controller')
if len({(r['method'],r['path']) for r in routes})!=len(routes): errors.append('Mapping trùng')
results=json.loads((OUT/'test-results.json').read_text(encoding='utf-8'))
for r in results['reports']:
    if len(r['cases'])!=r['tests']: errors.append('Số testcase không khớp XML '+r['name'])
if not results['success'] or any(results['total'][k] for k in ('errors','failures','skipped')):
    errors.append('Test không xanh hoàn toàn')
before=json.loads((OUT/'source-before.json').read_text(encoding='utf-8'))
changed=[path for path,digest in before.items() if not (ROOT/path).exists() or hashlib.sha256((ROOT/path).read_bytes()).hexdigest()!=digest]
if changed: errors.append('File nguồn thay đổi: '+str(changed))
report=dict(local_links_checked=links,controller_routes=route_count,tests=results['total'],
            test_classes=results['classes'],hashes_checked=len(before),changed_source_files=changed,errors=errors)
(OUT/'report-check.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(report,ensure_ascii=False,indent=2))
raise SystemExit(bool(errors))
