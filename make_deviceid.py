# -*- coding: utf-8 -*-
"""tocalls.yaml → decoded/assets/deviceid/tocalls.txt（TOCALL\\t厂商\\t型号\\t类别）。

来源：github.com/aprsorg/aprs-deviceid（CC BY-SA 2.0，需署名——见 NOTICE）。
只解析本项目需要的顶层 tocalls 段，不依赖 pyyaml。
"""
import io
import os
import re

ROOT = os.path.dirname(os.path.abspath(__file__))
src = io.open(os.path.join(ROOT, 'tocalls.yaml'), encoding='utf-8', errors='replace').read()

# 取 tocalls: 到下一个顶层段（mice: / ---）
i = src.find('tocalls:')
j = src.find('\nmice:', i)
if j < 0:
    j = src.find('\n---', i)
seg = src[i:j if j > 0 else len(src)]

entries = []
cur = None
for line in seg.splitlines():
    if re.match(r'^\s*-\s+tocall:', line):
        if cur:
            entries.append(cur)
        cur = {'tocall': line.split(':', 1)[1].strip()}
    elif cur is not None:
        m = re.match(r'^\s{2,}(\w+):\s*(.+)$', line)
        if m:
            cur[m.group(1)] = m.group(2).strip()
if cur:
    entries.append(cur)

out_dir = os.path.join(ROOT, 'decoded', 'assets', 'deviceid')
os.makedirs(out_dir, exist_ok=True)
rows = []
for e in entries:
    tc = e.get('tocall', '')
    if not tc:
        continue
    rows.append('\t'.join([
        tc,
        e.get('vendor', '').replace('\t', ' '),
        e.get('model', '').replace('\t', ' '),
        e.get('class', ''),
    ]))

dst = os.path.join(out_dir, 'tocalls.txt')

# 本软件的 TOCALL：官方库尚未收录（APRGQ 分配申请见 docs/tocall-request.txt），
# 先在本地补一条，让别人用同款 App 时能识别出「极光信标」。
# 官方登记通过后从 tocalls.yaml 同步，这里就不会重复。
if not any(r.startswith('APRGQ\t') for r in rows):
    rows.append('APRGQ\tBH6RGQ\t极光信标\tapp')
    rows.sort()

io.open(dst, 'w', encoding='utf-8', newline='\n').write('\n'.join(rows) + '\n')
classes = sorted(set(r.split('\t')[3] for r in rows if r.split('\t')[3]))
print('entries:', len(rows), '->', dst)
print('classes used:', classes)
print('sample:', rows[:3])
