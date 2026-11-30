"""Chỉ đọc nguồn; tạo bằng chứng và bản sao POM trong docs/report/."""
from pathlib import Path
import hashlib
import json
import re
import subprocess
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / 'docs/report'
NS = 'http://maven.apache.org/POM/4.0.0'
ET.register_namespace('', NS)
ET.register_namespace('xsi', 'http://www.w3.org/2001/XMLSchema-instance')

def snapshot():
    paths = list((ROOT/'src').rglob('*')) + [ROOT/'pom.xml', ROOT/'AGENTS.md']
    paths += [p for p in (ROOT/'docs').rglob('*') if OUT not in p.parents and '_verification/build' not in p.as_posix()]
    return {p.relative_to(ROOT).as_posix(): hashlib.sha256(p.read_bytes()).hexdigest()
            for p in sorted(paths) if p.is_file()}

def strip_comments(text):
    # Loại cả literal/text block để không đếm từ "record" trong JPQL là khai báo Java.
    tokens = r'"""[\s\S]*?"""|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|/\*[\s\S]*?\*/|//[^\n]*'
    return re.sub(tokens, lambda m: ''.join('\n' if c == '\n' else ' ' for c in m.group()), text)

inventory = []
for scope in ('main', 'test'):
    for p in sorted((ROOT/f'src/{scope}/java').rglob('*.java')):
        raw = p.read_text(encoding='utf-8')
        code = strip_comments(raw)
        package = re.search(r'\bpackage\s+([\w.]+);', code).group(1)
        declarations = [{'kind': m[0], 'name': m[1]} for m in re.findall(r'\b(class|interface|enum|record)\s+(\w+)', code)]
        inventory.append(dict(scope=scope, path=p.relative_to(ROOT).as_posix(), package=package,
                              declarations=declarations, entity=bool(re.search(r'@Entity\b', code))))
(OUT/'source-inventory.json').write_text(json.dumps(inventory, ensure_ascii=False, indent=2), encoding='utf-8')
if not (OUT/'source-before.json').exists():
    (OUT/'source-before.json').write_text(json.dumps(snapshot(), ensure_ascii=False, indent=2), encoding='utf-8')
tree = ET.parse(ROOT/'pom.xml')
build = tree.getroot().find('{'+NS+'}build')
def add(parent, tag, value=None):
    e = ET.SubElement(parent, '{'+NS+'}'+tag)
    e.text = value
    return e
add(build, 'directory', (OUT/'build').as_posix())
add(build, 'sourceDirectory', (ROOT/'src/main/java').as_posix())
add(build, 'testSourceDirectory', (ROOT/'src/test/java').as_posix())
add(add(add(build, 'resources'), 'resource'), 'directory', (ROOT/'src/main/resources').as_posix())
add(add(add(build, 'testResources'), 'testResource'), 'directory', (ROOT/'src/test/resources').as_posix())
for plugin in build.find('{'+NS+'}plugins'):
    if plugin.find('{'+NS+'}artifactId').text == 'maven-surefire-plugin':
        add(plugin.find('{'+NS+'}configuration'), 'workingDirectory', ROOT.as_posix())
ET.indent(tree)
tree.write(OUT/'verification-pom.xml', encoding='utf-8', xml_declaration=True)
print(json.dumps({'java_files':len(inventory), 'entities':sum(x['entity'] for x in inventory),
                  'commit':subprocess.check_output(['git','rev-parse','HEAD'], cwd=ROOT, text=True).strip()}, indent=2))
