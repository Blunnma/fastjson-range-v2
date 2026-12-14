/**
 * 全量功能测试（审计用，补充 smoke-test 未覆盖的边界/会话隔离/异常路径）。
 * 运行：node tools/full-test.mjs
 * 环境：BASE_URL，默认 http://127.0.0.1:7080
 */
import fs from 'fs';
import path from 'path';

const BASE = process.env.BASE_URL || 'http://127.0.0.1:7080';
const REPORT = path.resolve(process.cwd(), 'docs', 'FULL-TEST-REPORT.md');
const rows = [];
let failed = 0;

function jar() { return { cookie: '' }; }
async function req(session, method, p, body, ctype) {
  const opt = { method, headers: {} };
  if (session && session.cookie) opt.headers.Cookie = session.cookie;
  if (body !== undefined) {
    opt.body = typeof body === 'string' ? body : JSON.stringify(body);
    opt.headers['Content-Type'] = ctype || 'application/json';
  }
  const r = await fetch(BASE + p, opt);
  const text = await r.text();
  let json = null; try { json = JSON.parse(text); } catch (e) {}
  const sc = r.headers.get('set-cookie');
  if (session && sc) session.cookie = sc.split(';')[0];
  return { status: r.status, text, json, headers: r.headers };
}
function check(name, ok, detail) {
  rows.push({ name, ok: !!ok, detail: detail || '' });
  if (!ok) failed++;
  console.log((ok ? 'PASS' : 'FAIL') + '  ' + name + (detail ? '  ' + detail : ''));
}
const J = s => JSON.stringify(s);

(async () => {
  const A = jar(), B = jar();

  // ---------- 基础 ----------
  const page = await req(A, 'GET', '/range');
  check('page:/range', page.status === 200 && page.text.includes('漏洞知识库'), 'bytes=' + page.text.length);
  const health = await req(A, 'GET', '/api/range/health');
  check('api/range/health', health.status === 200 && health.json && health.json.ok === true, J(health.json));
  const ver = await req(A, 'GET', '/api/range/version');
  check('api/range/version', ver.status === 200 && ver.json && ver.json.fastjsonVersion && ver.json.fastjsonLibraryVersion, J({ v: ver.json && ver.json.fastjsonVersion, lib: ver.json && ver.json.fastjsonLibraryVersion }));

  // ---------- 知识库 ----------
  const list = await req(A, 'GET', '/api/knowledge/list');
  const articles = (list.json || []);
  check('knowledge/list', list.status === 200 && Array.isArray(articles) && articles.length >= 29, 'count=' + articles.length);
  let badArticles = [];
  for (const a of articles) {
    const d = await req(A, 'GET', '/api/knowledge/' + encodeURIComponent(a.id));
    if (!(d.status === 200 && d.json && d.json.html && d.json.html.length > 50)) badArticles.push(a.id + ':' + d.status);
  }
  check('knowledge/each-article', badArticles.length === 0, badArticles.join(','));
  const se = await req(A, 'GET', '/api/knowledge/search?q=JNDI');
  check('knowledge/search', se.status === 200 && Array.isArray(se.json) && se.json.length >= 1, 'hits=' + (se.json && se.json.length));
  const seMissing = await req(A, 'GET', '/api/knowledge/search');
  check('knowledge/search-missing-q', seMissing.status === 400 || seMissing.status === 500, 'status=' + seMissing.status);
  const nf = await req(A, 'GET', '/api/knowledge/__not_exist__');
  check('knowledge/404', nf.status === 404 && nf.json && nf.json.success === false, 'status=' + nf.status);
  const src = await req(A, 'GET', '/api/knowledge/source?className=com.alibaba.fastjson.JSON');
  check('knowledge/source', src.status === 200 && src.text.length > 1000, 'bytes=' + src.text.length);
  const srcMissing = await req(A, 'GET', '/api/knowledge/source');
  check('knowledge/source-missing', srcMissing.status === 400, 'status=' + srcMissing.status);

  // ---------- 受管运行 ----------
  const run1 = await req(A, 'POST', '/api/poc/run', { scenarioId: 'expert', endpoint: '/api/parse', payload: '{"a":1}', expected: 'auto' });
  const rid = run1.json && run1.json.rid;
  check('poc/run', run1.status === 200 && rid && run1.json.status === 'done', 'rid=' + rid + ' verify=' + (run1.json && run1.json.verifyStatus));
  const get1 = await req(A, 'GET', '/api/poc/run/' + rid);
  check('poc/get-own', get1.status === 200 && get1.json && get1.json.rid === rid, 'status=' + get1.status);
  const getB = await req(B, 'GET', '/api/poc/run/' + rid);
  check('poc/cross-session-404', getB.status === 404, 'status=' + getB.status);
  const bad = await req(A, 'POST', '/api/poc/run', '{bad json');
  check('poc/invalid-json', bad.status === 400, 'status=' + bad.status);
  const nullBody = await req(A, 'POST', '/api/poc/run', 'null', 'application/json');
  check('poc/null-body-400', nullBody.status === 400, 'status=' + nullBody.status);
  const beaconBad = await req(A, 'POST', '/api/verify/beacon?rid=r000-nonexistent', 'x');
  check('verify/beacon-invalid-404', beaconBad.status === 404, 'status=' + beaconBad.status);
  const beaconOk = await req(A, 'POST', '/api/verify/beacon?rid=' + rid, 'demo');
  check('verify/beacon-valid', beaconOk.status === 200 && beaconOk.json && beaconOk.json.ok === true, 'status=' + beaconOk.status);
  const outputBad = await req(A, 'POST', '/api/verify/output?rid=r000-nonexistent', 'x');
  check('verify/output-invalid-404', outputBad.status === 404, 'status=' + outputBad.status);
  const noPayload = await req(A, 'POST', '/api/poc/run', { scenarioId: 'expert', endpoint: '/api/parse' });
  check('poc/missing-payload-handled', noPayload.status === 200 || noPayload.status === 400, 'status=' + noPayload.status);
  const badEp = await req(A, 'POST', '/api/poc/run', { scenarioId: 'expert', endpoint: '/api/not-exist', payload: '{}' });
  check('poc/bad-endpoint-handled', badEp.status === 200 && badEp.json && badEp.json.status === 'done', 'status=' + badEp.status + ' parseStatus=' + (badEp.json && badEp.json.parseStatus));

  // 并发 10 个 run
  const rs = await Promise.all(Array.from({ length: 10 }, (_, i) =>
    req(A, 'POST', '/api/poc/run', { scenarioId: 'expert', endpoint: '/api/parse', payload: '{"i":' + i + '}' })));
  const okCount = rs.filter(r => r.status === 200 && r.json && r.json.rid).length;
  const uniq = new Set(rs.map(r => r.json && r.json.rid)).size;
  check('poc/concurrent-10', okCount === 10 && uniq === 10, 'ok=' + okCount + ' unique=' + uniq);

  // ---------- 会话 ----------
  const sid = await req(A, 'GET', '/api/session/id');
  check('session/id', sid.status === 200 && sid.json && sid.json.sid, 'sid=' + (sid.json && sid.json.sid));
  const usage = await req(A, 'GET', '/api/session/usage');
  check('session/usage', usage.status === 200 && usage.json && usage.json.runs >= 1, J(usage.json));
  const writes = await req(A, 'GET', '/api/session/writes');
  check('session/writes', writes.status === 200 && writes.json && typeof writes.json.totalFiles === 'number', J({ total: writes.json && writes.json.totalFiles }));
  const cleanup = await req(A, 'POST', '/api/poc/run/' + rid + '/cleanup');
  check('poc/cleanup', cleanup.status === 200 && cleanup.json && cleanup.json.ok === true, J(cleanup.json));
  const afterCleanup = await req(A, 'GET', '/api/poc/run/' + rid);
  check('poc/after-cleanup-404', afterCleanup.status === 404, 'status=' + afterCleanup.status);
  const cleanAll = await req(A, 'POST', '/api/session/cleanup-writes', { scope: 'runs' });
  check('session/cleanup-runs', cleanAll.status === 200 && cleanAll.json && cleanAll.json.success === true, J(cleanAll.json));
  const usage2 = await req(A, 'GET', '/api/session/usage');
  check('session/usage-after-clean', usage2.json && usage2.json.runs === 0, J(usage2.json));

  // ---------- 运行时 ----------
  const rt = await req(A, 'GET', '/api/runtime/list');
  check('runtime/list', rt.status === 200 && rt.json && typeof rt.json.switchEnabled === 'boolean', 'switchEnabled=' + (rt.json && rt.json.switchEnabled));
  const vers = await req(A, 'GET', '/api/range/versions');
  check('range/versions', vers.status === 200 && vers.json && Array.isArray(vers.json.fastjsonVersions), 'n=' + (vers.json && vers.json.fastjsonVersions && vers.json.fastjsonVersions.length));

  // ---------- 静态资源 & 错误处理 ----------
  for (const p of ['/range/dep-tool.js', '/range/wallpaper-fx.js']) {
    const r = await req(A, 'GET', p);
    check('static:' + p, r.status === 200 && r.text.length > 500, 'bytes=' + r.text.length);
  }
  const nfApi = await req(A, 'GET', '/api/__not_exist__');
  check('api/404', nfApi.status === 404, 'status=' + nfApi.status);
  const method = await req(A, 'POST', '/api/knowledge/list', {});
  check('api/405', method.status === 405, 'status=' + method.status);

  // ---------- 报告 ----------
  const passed = rows.length - failed;
  console.log(`SUMMARY ${passed}/${rows.length}`);
  const md = ['# 全量功能测试报告', '', `- 时间：${new Date().toISOString()}`, `- BASE_URL：${BASE}`, `- 结果：**${passed}/${rows.length}**`, '', '| 结果 | 用例 | 详情 |', '|---|---|---|',
    ...rows.map(r => `| ${r.ok ? 'PASS' : 'FAIL'} | ${r.name} | ${String(r.detail).replace(/\|/g, '\\|')} |`)].join('\n');
  fs.mkdirSync(path.dirname(REPORT), { recursive: true });
  fs.writeFileSync(REPORT, md);
  process.exit(failed ? 1 : 0);
})();
