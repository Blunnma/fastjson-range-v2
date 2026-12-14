import fs from 'fs';
import path from 'path';
const file = path.resolve(process.cwd(), '..', 'fastjson-rangefield', 'src', 'main', 'resources', 'templates', 'login.html');
const html = fs.readFileSync(file, 'utf8');
const start = html.indexOf('const SCENARIOS = [');
const end = html.indexOf('\n];', start);
const arrText = html.slice(start + 'const SCENARIOS = '.length, end + 2);
let arr;
try { arr = new Function('return ' + arrText)(); } catch (e) { console.error('EVAL_FAIL', e.message); process.exit(1); }
let idx = 0;
const rows = [];
for (const g of arr) {
  const group = String(g.g || '').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&');
  for (const it of g.items) {
    if (it.hiddenFromNav) continue;
    idx++;
    rows.push({ idx, group, id: it.id, label: it.label, title: it.title, ep: it.ep, hasPayload: !!it.Payload, meta: it.meta || [] });
  }
}
console.log(JSON.stringify(rows, null, 2));
console.error('COUNT=' + rows.length + ' groups=' + arr.length);
