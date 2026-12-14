/**
 * 静态校验每篇文章的 Payload(JSON) 语法是否有效。
 * 运行：node tools/payload-check.mjs
 *
 * 两类"预期非法"的 payload 不计失败：
 *  - 报错探测类（detect-*）：故意畸形（不闭合、引号错位），用于触发 JSONException
 *  - 带 `...` / `<PLACEHOLDER>` 省略占位的教学片段：本身不是完整 JSON
 */
import fs from 'fs';
import path from 'path';
const ROOT = path.resolve(process.cwd(), 'content', 'knowledge');
function walk(d, out = []) { for (const n of fs.readdirSync(d)) { const p = path.join(d, n); const s = fs.statSync(p); if (s.isDirectory()) walk(p, out); else if (p.endsWith('.md')) out.push(p); } return out; }
let ok = 0, fail = 0, none = 0, expected = 0;
for (const f of walk(ROOT)) {
  const t = fs.readFileSync(f, 'utf8');
  const m = /```json\s*([\s\S]*?)```/.exec(t);
  if (!m) { none++; console.log('NO-PAYLOAD', path.basename(f)); continue; }
  const body = m[1];
  const name = path.basename(f);
  const placeholder = /(^|[^.\w])\.\.\.(\s|$|")|<[A-Z_]+>/.test(body);
  const probe = /^detect-/.test(name);
  try { JSON.parse(body); ok++; console.log('PASS', name); }
  catch (e) {
    if (probe || placeholder) { expected++; console.log('EXPECTED-MALFORMED', name, '—', probe ? '报错探测（故意畸形）' : '含占位符（教学片段）'); }
    else { fail++; console.log('FAIL', name, e.message); }
  }
}
console.log('SUMMARY ok=' + ok + ' fail=' + fail + ' expected-malformed=' + expected + ' none=' + none);
process.exit(fail === 0 ? 0 : 1);
