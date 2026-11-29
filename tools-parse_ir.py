import struct, re, os, sys

IR = r'D:\AI\tv\firmware\ir\ir_table.bin'
VENUS = r'D:\AI\tv\firmware\venus.kl.txt'
NEC_KL = r'D:\AI\tv\firmware\nec.kl.txt'

def load_kl(path):
    m = {}
    if not os.path.exists(path):
        return m
    for line in open(path, encoding='utf-8', errors='replace'):
        line = line.strip()
        if not line or line.startswith('#'):
            continue
        parts = line.split()
        if len(parts) >= 3 and parts[0] == 'key':
            try:
                code = int(parts[1], 0)
            except ValueError:
                continue
            m[code] = parts[2]
    return m

venus = load_kl(VENUS)
nec = load_kl(NEC_KL)

data = open(IR, 'rb').read()
count = struct.unpack_from('<I', data, 0)[0]
print(f"header: entries={count}  magic={struct.unpack_from('<I', data, 4)[0]:#x}  filesize={len(data)}")

rows = []
off = 8
for i in range(count):
    if off + 8 > len(data):
        break
    flag, keyid, addr, naddr, cmd, ncmd = struct.unpack_from('<HHBBBB', data, off)
    off += 8
    name = venus.get(keyid) or nec.get(keyid) or '?'
    ok_addr = (addr ^ naddr) == 0xFF
    ok_cmd = (cmd ^ ncmd) == 0xFF
    rows.append((keyid, name, addr, naddr, cmd, ncmd, ok_addr, ok_cmd))

print(f"parsed: {len(rows)}")
bad = [r for r in rows if not (r[6] and r[7])]
print(f"странных записей (не комплемент): {len(bad)}")
for r in bad[:10]:
    print(f"   key={r[0]:4d} {r[1]:24s} addr={r[2]:#04x}~{r[3]:#04x} cmd={r[4]:#04x}~{r[5]:#04x}")

WANT = ['POWER','DPAD_UP','DPAD_DOWN','DPAD_LEFT','DPAD_RIGHT','DPAD_CENTER',
        'BACK','HOME','MENU','VOLUME_UP','VOLUME_DOWN','VOLUME_MUTE','TV_INPUT',
        'CHANNEL_UP','CHANNEL_DOWN','INFO','TV_TELETEXT','1','2','3','4','5','6','7','8','9','0']

print("\n=== НУЖНЫЕ КЛАВИШИ ===")
found = {}
for keyid, name, addr, naddr, cmd, ncmd, oka, okc in rows:
    if name in WANT and name not in found:
        found[name] = (keyid, addr, cmd)
        print(f"{name:14s} key={keyid:4d} addr={addr:#04x} cmd={cmd:#04x}  ~addr={naddr:#04x} ~cmd={ncmd:#04x}  ok={oka and okc}")

missing = [w for w in WANT if w not in found]
print("\nнет в таблице:", ', '.join(missing) if missing else 'все найдены')

print("\n=== ВСЕ ЗАПИСИ (name, key, addr, cmd) ===")
with open(r'D:\AI\tv\firmware\ir_codes.csv', 'w', encoding='utf-8') as f:
    f.write("key_id,name,addr,cmd,addr_ok,cmd_ok\n")
    for r in rows:
        f.write(f"{r[0]},{r[1]},{r[2]:#04x},{r[4]:#04x},{r[6]},{r[7]}\n")
        print(f"{r[1]:26s} {r[0]:4d}  {r[2]:#04x}  {r[4]:#04x}")
