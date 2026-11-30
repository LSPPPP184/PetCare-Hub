"""Chèn số liệu có thể tái lập vào FACTS.md, không sửa mã nguồn/cấu hình gốc."""
from pathlib import Path
from collections import Counter, defaultdict
import json
import re
import hashlib
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT/'docs/report'
inventory = json.loads((OUT/'source-inventory.json').read_text(encoding='utf-8'))

def link(path, name=None):
    return f'[{name or path}](../../{path})'

def packages():
    result = []
    for scope in ('main', 'test'):
        result += [f'### Mã {"ứng dụng" if scope == "main" else "kiểm thử"}', '',
                   '| Package (liên kết thư mục) | File .java | class | interface | enum | record |',
                   '| --- | ---: | ---: | ---: | ---: | ---: |']
        groups = defaultdict(list)
        for row in inventory:
            if row['scope'] == scope: groups[row['package']].append(row)
        total = Counter()
        for package, rows in sorted(groups.items()):
            counts = Counter(d['kind'] for row in rows for d in row['declarations'])
            total.update(counts)
            total['files'] += len(rows)
            result.append(f'| {link("src/"+scope+"/java/"+package.replace(".","/"), package)} | {len(rows)} | '+
                          ' | '.join(str(counts[k]) for k in ('class','interface','enum','record'))+' |')
        result += [f'| **Tổng {scope}** | **{total["files"]}** | '+
                   ' | '.join(f'**{total[k]}**' for k in ('class','interface','enum','record'))+' |', '']
        primary = Counter(d['kind'] for row in inventory if row['scope']==scope for d in row['declarations']
                          if d['name'] == Path(row['path']).stem)
        result.append('Kiểu chính trùng tên file (không cộng kiểu lồng): '+', '.join(f'{k} = {primary[k]}' for k in ('class','interface','enum','record'))+'.\n')
    return '\n'.join(result)

def fields(path):
    text = path.read_text(encoding='utf-8')
    lines = text.splitlines()
    out = []
    for i, line in enumerate(lines):
        m = re.search(r'\b(?:private|protected)\s+(?!static\b)([\w.<>?, ]+?)\s+(\w+)\s*(?:=[^;]*)?;', line)
        if not m: continue
        prefix = line[:m.start()].strip()
        j = i-1
        if not prefix or prefix.startswith('@'):
            extra = []
            while j >= 0 and lines[j].strip() and (lines[j].strip().startswith('@') or
                    lines[j].strip().startswith(('inverseJoinColumns', 'joinColumns'))):
                if re.search(r'\b(class|interface|private|protected|public)\b', lines[j]) or lines[j].rstrip().endswith(';'):
                    break
                extra.insert(0, lines[j].strip()); j-=1
            prefix = ' '.join(extra+[prefix]).strip()
        out.append((m.group(2), m.group(1).strip(), prefix, i+1))
    return out

def entities():
    result=[]
    for row in inventory:
        if not row['entity'] or row['scope']!='main': continue
        p=ROOT/row['path']; text=p.read_text(encoding='utf-8')
        table=re.search(r'@Table\(name\s*=\s*"([^"]+)"',text).group(1)
        result += [f'#### {p.stem} → `{table}`', '', f'Nguồn: {link(row["path"])}.', '',
                   '| Trường Java | Kiểu Java | Mapping/ràng buộc khai báo trực tiếp |', '| --- | --- | --- |']
        for name,kind,annotations,line in fields(p):
            result.append(f'| `{name}` | `{kind}` | `{annotations.replace("|", "&#124;")}` |' if annotations else
                          f'| `{name}` | `{kind}` | Không khai báo annotation trên trường; không tự suy ra NOT NULL/UNIQUE. |')
        result.append('')
    for relative in ('src/main/java/com/petcare/domain/QuizMatchSnapshot.java','src/main/java/com/petcare/dto/QuizAnswers.java'):
        p=ROOT/relative
        result += [f'#### Giá trị nhúng {p.stem} (không phải entity)', '',f'Nguồn: {link(relative)}.', '',
                   '| Trường | Kiểu | Annotation |','| --- | --- | --- |']
        for name,kind,annotation,line in fields(p): result.append(f'| `{name}` | `{kind}` | `{annotation}` |')
        result.append('')
    return '\n'.join(result)

def routes():
    rows=[]
    for p in sorted((ROOT/'src/main/java/com/petcare/controller').glob('*.java')):
        text=p.read_text(encoding='utf-8')
        prefix=re.search(r'@RequestMapping\("([^"]+)"\)',text)
        prefix=prefix.group(1) if prefix else ''
        for m in re.finditer(r'@(Get|Post)Mapping(?:\("([^"]*)"\))?\s+(?:@[^\n]+\s+)?(?:public\s+)?String\s+(\w+)\s*\(',text):
            path=prefix+(m.group(2) or '')
            role='Khách, CUSTOMER, STAFF, ADMIN'
            if path.startswith('/admin'): role='ADMIN'
            elif path.startswith('/staff'): role='STAFF, ADMIN'
            elif path.startswith('/quiz/history'): role='CUSTOMER, STAFF, ADMIN; lịch sử riêng'
            elif path.startswith(('/cart','/checkout','/orders','/my-pets','/membership','/subscriptions')): role='CUSTOMER; dữ liệu riêng'
            elif path.startswith('/appointments') and path!='/appointments/services': role='CUSTOMER; dữ liệu riêng'
            purpose={
                'AuthController':{'login':'Đăng nhập','register':'Đăng ký'},
                'PageController':{'home':'Trang chủ','admin':'Dashboard quản trị','staff':'Bàn làm việc nhân viên','oldAdmin':'Chuyển hướng /admin','oldStaff':'Chuyển hướng /staff','forbidden':'Phản hồi HTTP 403'},
                'ProductController':{'catalog':'Danh mục công khai','detail':'Chi tiết sản phẩm đang hiển thị','manage':'Danh mục quản lý','create':'Form tạo theo ProductType','edit':'Form sửa kèm version','save':'Tạo/sửa sản phẩm','hide':'Ẩn sản phẩm'},
                'AppointmentController':{'services':'Chọn dịch vụ','slots':'Xem khung giờ','confirm':'Form xác nhận và dự tính quyền lợi','book':'Đặt lịch','mine':'Lịch hẹn của tôi','detail':'Chi tiết lịch','cancel':'Hủy lịch theo mốc 2 giờ'},
                'StaffAppointmentController':{'schedule':'Lịch làm việc theo ngày','detail':'Chi tiết lịch được quản lý','start':'Bắt đầu lịch','finish':'Hoàn tất lịch','cancel':'Hủy lịch BOOKED'},
                'StaffOrderController':{'list':'Lọc đơn theo trạng thái','detail':'Chi tiết đơn quản lý','confirm':'Xác nhận và trừ kho','ship':'Chuyển đang giao','complete':'Hoàn tất, phát event','cancel':'Hủy và hoàn kho nếu đã xác nhận'},
                'OrderController':{'history':'Lịch sử đơn riêng','detail':'Chi tiết đơn riêng','cancel':'Hủy đơn riêng theo State'},
                'CartController':{'cart':'Xem giỏ','add':'Thêm sản phẩm','quantity':'Đổi số lượng theo ID sản phẩm','remove':'Xóa sản phẩm khỏi giỏ','checkout':'Form đặt hàng','place':'Chốt đơn từ giỏ'},
                'MatchingController':{'form':'Form quiz','submit':'Chấm điểm quiz','results':'Kết quả gần nhất trong phiên','history':'Lịch sử quiz riêng','detail':'Bản chụp kết quả riêng'},
                'LoyaltyController':{'mine':'Thẻ thành viên riêng','redeem':'Đổi 100 điểm','members':'Danh sách/lọc hạng','member':'Thẻ của khách chọn','adjust':'Điều chỉnh điểm có lý do'},
                'SubscriptionController':{'mine':'Gói của tôi','active':'Gói đang hoạt động','cancel':'Hủy gói riêng','renew':'Tạo đơn gia hạn'},
                'OwnedPetController':{'list':'Thú cưng sở hữu','create':'Form thêm thú','save':'Lưu thú và sinh lịch tiêm','detail':'Hồ sơ sức khỏe riêng','edit':'Form sửa mô tả','update':'Lưu mô tả có version','reschedule':'Dời lịch tiêm riêng'},
                'StaffPetHealthController':{'alerts':'Cảnh báo lịch tiêm','pets':'Danh sách hồ sơ thú','detail':'Hồ sơ sức khỏe','form':'Form thêm bản ghi sức khỏe','add':'Thêm bản ghi sức khỏe','complete':'Xác nhận đã tiêm','reschedule':'Dời lịch tiêm'},
                'DemoDateController':{'page':'Trang giả lập ngày sức khỏe; chỉ profile demo','simulate':'Tiến ngày sức khỏe; chỉ profile demo'},
            }.get(p.stem,{}).get(m.group(3),m.group(3))
            rows.append(dict(method=m.group(1).upper(),path=path,role=role,purpose=purpose,source=p.relative_to(ROOT).as_posix(),handler=m.group(3)))
    (OUT/'routes.json').write_text(json.dumps(rows,ensure_ascii=False,indent=2),encoding='utf-8')
    table=['| HTTP | Đường dẫn | Chức năng | Vai trò được phép | Controller |','| --- | --- | --- | --- | --- |']
    table += [f'| {r["method"]} | `{r["path"]}` | {r["purpose"]} | {r["role"]} | {link(r["source"],Path(r["source"]).stem+"."+r["handler"])} |' for r in rows]
    return f'Đếm thực tế **{len(rows)} mapping controller** bằng annotation; chi tiết máy đọc: [routes.json](routes.json).\n\n'+'\n'.join(table)

def tests():
    reports=[]
    for p in sorted((OUT/'build/surefire-reports').glob('TEST-*.xml')):
        e=ET.parse(p).getroot()
        reports.append(dict(name=e.attrib['name'],**{k:int(e.attrib[k]) for k in ('tests','failures','errors','skipped')},
                            time=float(e.attrib['time']), cases=[c.attrib['name'] for c in e.findall('testcase')]))
    total={k:sum(r[k] for r in reports) for k in ('tests','failures','errors','skipped')}
    log=(OUT/'maven-test.log').read_text(encoding='utf-8-sig')
    result=dict(total=total,classes=len(reports),success='BUILD SUCCESS' in log,reports=reports)
    (OUT/'test-results.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
    table=['| Lớp test (nguồn) | Ca chạy | Thất bại | Lỗi | Bỏ qua |','| --- | ---: | ---: | ---: | ---: |']
    for r in reports:
        table.append('| '+link('src/test/java/'+r['name'].replace('.','/')+'.java',r['name'])+' | '+
                     ' | '.join(str(r[k]) for k in ('tests','failures','errors','skipped'))+' |')
    table.append('| **Tổng** | '+' | '.join(f'**{total[k]}**' for k in ('tests','failures','errors','skipped'))+' |')
    return f'**{"BUILD SUCCESS" if result["success"] else "CHƯA THÀNH CÔNG"} - {total["tests"]} ca, {total["failures"]} failures, {total["errors"]} errors, {total["skipped"]} skipped; {len(reports)} lớp có báo cáo Surefire.**\n\n'+'\n'.join(table)

def docs_index():
    paths=sorted(p for p in (ROOT/'docs').rglob('*.md') if OUT not in p.parents and 'build' not in p.parts)
    return '\n'.join('- '+link(p.relative_to(ROOT).as_posix()) for p in paths)

if __name__=='__main__':
    p=OUT/'FACTS.md'
    content=p.read_text(encoding='utf-8')
    for name,fn in [('PACKAGES',packages),('ENTITIES',entities),('ROUTES',routes),('TESTS',tests),('DOCS',docs_index)]:
        start=f'<!-- BEGIN {name} -->'; end=f'<!-- END {name} -->'
        content=re.sub(re.escape(start)+r'.*?'+re.escape(end),lambda _:start+'\n\n'+fn()+'\n\n'+end,content,flags=re.S)
    p.write_text(content,encoding='utf-8')
    before=json.loads((OUT/'source-before.json').read_text(encoding='utf-8'))
    changes=[path for path,digest in before.items() if not (ROOT/path).exists() or hashlib.sha256((ROOT/path).read_bytes()).hexdigest()!=digest]
    (OUT/'scope-check.json').write_text(json.dumps(dict(checked_files=len(before),changed_files=changes),indent=2),encoding='utf-8')
    print(json.dumps(dict(packages=packages(),test_summary=json.loads((OUT/'test-results.json').read_text(encoding='utf-8'))['total'],changed_files=changes),ensure_ascii=False))
