"""Fetches the generated takes into takes/ and writes index.html. Run with the path of the session log that holds the links."""
import json
import re
import sys
import urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent

GROUPS = [
    ("breath_1", "Breathing 1: under 60% air", "Breathing", "1gIH7tSuvze65vyDxlzw 8a0b2g4OCOUW5fKFZWdk R7rCU8h9REOsPsloSZKV 7oxvdx9J8p9Scd9MMYy2"),
    ("breath_2", "Breathing 2: under 35% air", "Breathing", "wvKJMaE9JiuQ0wxKJ9qV uwwy5W5m9t0mvrkGkxSJ sQpcDexkeVH4XnDzjlRs 79aR7tMRC8Q86vDYubxm"),
    ("breath_3", "Breathing 3: under 15% air", "Breathing", "pvuwSblWdGji6Hx0Iuvr HnqnsxRKYPcgXbfkNxob zUZldlm3aclrNqUHxdfA l6kCJUf2QIQO2NHvXxoW"),
    ("breath_4", "Breathing 4: out of air", "Breathing", "a75XaVFtuKALvbRaCvyX LcMnWoSFo3joWRnRK9u8 68kNDp6ujdtpjvtlFvAU rutfapWdt3R2hx0sTSXP"),
    ("refill", "Filter refill and relief", "Breathing", "u2LmO3s2NH1QReY8mPAT pQJThGNRqepaF7NPgBGS F2VnkD5qT1PUqQiMzE7r wbQDCCzMdtyPBeEpFzm6"),
    ("winch", "Winch motor", "Cage ride", "K5HY3D6k7EhYiX7E5ykr JtTMTQxrIZFN4z4yipWR d4GkicHKoDN8Q9nOR2YV DT7k0iLJBMQxsDf8WXd9"),
    ("creak", "Cable creak", "Cage ride", "U93cW4BuiaRxqMxpdTjR 84aUq6fFe6FCCzsUCkak DO4CEb1FTXTEPHxEtkCH TKpXVqan0IWRTOMfzN2q"),
    ("rattle", "Cage rattle", "Cage ride", "cxyy7hYtPeBK1qO7x1f0 R4Il8hYBWsXSK9mBmHmd NbOGD0JXSpQoRDmkVemr rKbHVXSRAHPuGlEkJcwI"),
    ("arrive", "Arrival clunk", "Cage ride", "bZGv067RJddC0G00Hzjx u7DgJ4B6BjPRAy68iXvf VhFIOXeEjaY9T2SGhGSZ 6W9KYTOQJVCa6zzE1st3"),
    ("gate", "Cage gate", "Cage ride", "nOEH5RMgtckS5PYoiY18 ZCZa5gzB5RZ9qiWvRP4t M1pXUvUIdJsmNCliUtT9 RNFNtfmBKM6JIlEl0X66"),
]

PAGE = """<!doctype html>
<meta charset="utf-8">
<title>Hollow Crust sounds</title>
<style>
  body { font: 15px system-ui, sans-serif; background: #17141a; color: #e8e2d6; max-width: 900px; margin: 24px auto; padding: 0 16px; }
  h2 { border-bottom: 1px solid #4a4250; padding-bottom: 4px; }
  section { margin: 16px 0; padding: 12px; background: #221e27; border-radius: 8px; }
  .take { display: flex; gap: 10px; align-items: center; margin: 6px 0; }
  audio { flex: 1; height: 32px; }
  input[type=text] { width: 100%; box-sizing: border-box; background: #17141a; color: inherit; border: 1px solid #4a4250; padding: 6px; }
  button { font: inherit; padding: 8px 18px; margin-right: 10px; }
</style>
<h1>Hollow Crust sounds</h1>
<div id="list"></div>
<p><button id="save">Save picks</button><button id="run">Play breathing picks in order</button><span id="status"></span></p>
<script>
const groups = GROUPS;
const list = document.getElementById('list');
let part = '';
for (const g of groups) {
  if (g.part !== part) { part = g.part; list.insertAdjacentHTML('beforeend', `<h2>${part}</h2>`); }
  const takes = g.takes.map((t, i) => `<div class="take"><label><input type="radio" name="${g.id}" value="${i + 1}"> ${i + 1}</label>
    <audio controls preload="metadata" src="${t}"></audio></div>`).join('');
  list.insertAdjacentHTML('beforeend', `<section><b>${g.title}</b>${takes}
    <div class="take"><label><input type="radio" name="${g.id}" value="none"> none of these</label></div>
    <input type="text" id="note-${g.id}" placeholder="notes"></section>`);
}
document.addEventListener('play', e => document.querySelectorAll('audio').forEach(a => a !== e.target && a.pause()), true);
const picked = id => document.querySelector(`input[name=${id}]:checked`)?.value;
fetch('choices.json', {cache: 'no-store'}).then(r => r.ok ? r.json() : {}).then(saved => {
  for (const [id, c] of Object.entries(saved)) {
    const radio = document.querySelector(`input[name=${id}][value="${c.pick}"]`);
    if (radio) radio.checked = true;
    const note = document.getElementById('note-' + id);
    if (note) note.value = c.note || '';
  }
});
document.getElementById('save').onclick = async () => {
  const out = {};
  for (const g of groups) out[g.id] = {pick: picked(g.id) || '', note: document.getElementById('note-' + g.id).value};
  const r = await fetch('save', {method: 'POST', body: JSON.stringify(out, null, 2)});
  document.getElementById('status').textContent = r.ok ? 'Saved' : 'Save failed';
};
document.getElementById('run').onclick = () => {
  const queue = groups.filter(g => g.part === 'Breathing' && picked(g.id) && picked(g.id) !== 'none')
    .map(g => document.querySelectorAll(`input[name=${g.id}]`)[picked(g.id) - 1].closest('.take').querySelector('audio'));
  queue.forEach((a, i) => a.onended = () => { a.onended = null; if (queue[i + 1]) queue[i + 1].play(); });
  if (queue[0]) { queue[0].currentTime = 0; queue[0].play(); }
};
</script>
"""


def main():
    log = Path(sys.argv[1]).read_text(encoding="utf-8", errors="replace").replace("\\u0026", "&")
    (HERE / "takes").mkdir(exist_ok=True)
    out, missing = [], []
    for key, title, part, ids in GROUPS:
        takes = []
        for n, generation in enumerate(ids.split(), 1):
            path = HERE / "takes" / f"{key}_{n}.mp3"
            if not path.exists():
                found = re.findall(r"https://elevenlabsusercontent\.com/[^\"\\ ]*?/" + generation
                                   + r"/content\.mp3\?Expires=\d+&KeyName=[\w-]+&Signature=[\w=-]+", log)
                if not found:
                    missing.append(f"{key}_{n} {generation}")
                    continue
                with urllib.request.urlopen(found[-1], timeout=60) as r:
                    path.write_bytes(r.read())
            takes.append(f"takes/{path.name}")
        out.append({"id": key, "title": title, "part": part, "takes": takes})
    (HERE / "index.html").write_text(PAGE.replace("GROUPS;", json.dumps(out) + ";"), encoding="utf-8")
    print("takes:", sum(len(g["takes"]) for g in out), "missing:", missing)


if __name__ == "__main__":
    main()
