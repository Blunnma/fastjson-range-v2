/**
 * 全站冒烟测试：知识库/调用链/搜索/业务站点/业务接口/专家接口/源码接口。
 * 运行：node tools/smoke-test.mjs   （要求服务已在 BASE_URL，默认 127.0.0.1:7080）
 * 产出：docs/SMOKE-TEST-REPORT.md + 控制台摘要；失败退出码 1。
 */
import fs from 'fs';
import path from 'path';

const BASE = process.env.BASE_URL || 'http://127.0.0.1:7080';
const REPORT = path.resolve(process.cwd(), 'docs', 'SMOKE-TEST-REPORT.md');
const rows = [];
let failed = 0;

async function req(method, p, body, ctype) {
  const opt = { method, headers: {} };
  if (body !== undefined) { opt.body = typeof body === 'string' ? body : JSON.stringify(body); opt.headers['Content-Type'] = ctype || 'application/json'; }
  const r = await fetch(BASE + p, opt);
  const text = await r.text();
  let json = null; try { json = JSON.parse(text); } catch (e) {}
  return { status: r.status, text, json };
}
function check(name, ok, detail) {
  rows.push({ name, ok: !!ok, detail: detail || '' });
  if (!ok) failed++;
  console.log((ok ? 'PASS' : 'FAIL') + '  ' + name + (detail ? '  ' + detail : ''));
}

(async () => {
  // 1) 版本
  const ver = await req('GET', '/api/range/version');
  check('version', ver.status === 200 && ver.json && ver.json.mode, JSON.stringify(ver.json || {}));
  // 2) 列表
  const list = await req('GET', '/api/knowledge/list');
  check('knowledge/list', list.status === 200 && Array.isArray(list.json) && list.json.length >= 12, 'count=' + (list.json ? list.json.length : 0));
  const articles = (list.json || []);
  // 3) 每篇文章
  let chainArticles = 0, payloadArticles = 0;
  for (const a of articles) {
    const d = await req('GET', '/api/knowledge/' + encodeURIComponent(a.id));
    const ok = d.status === 200 && d.json && d.json.html && d.json.html.length > 50;
    check('article:' + a.id, ok, 'html=' + (d.json && d.json.html ? d.json.html.length : 0));
    if (d.json && d.json.chain) {
      chainArticles++;
      const nodes = (d.json.chain.nodes || []);
      check('chain:' + a.id, nodes.length >= 2, 'nodes=' + nodes.length);
      const withCode = nodes.filter(n => n.code).length;
      check('chain-code:' + a.id, withCode >= nodes.length - 1, withCode + '/' + nodes.length);
    }
    if (d.json && d.json.html && d.json.html.indexOf('Payload') >= 0) payloadArticles++;
  }
  check('chain-articles>=8', chainArticles >= 8, 'chainArticles=' + chainArticles);
  check('payload-sections', payloadArticles >= 8, 'payloadArticles=' + payloadArticles);
  // 4) 校验
  const val = await req('GET', '/api/knowledge/validate');
  check('knowledge/validate', val.status === 200 && Array.isArray(val.json) && val.json.length === 0, 'issues=' + (val.json ? val.json.length : '?'));
  // 5) 搜索
  const se = await req('GET', '/api/knowledge/search?q=JNDI');
  check('knowledge/search', se.status === 200 && Array.isArray(se.json) && se.json.length >= 1, 'hits=' + (se.json ? se.json.length : 0));
  // 6) 真实源码
  const src = await req('GET', '/api/knowledge/source?className=com.alibaba.fastjson.JSON');
  check('knowledge/source', src.status === 200 && src.text.length > 1000, 'bytes=' + src.text.length);
  // 7) 业务页面
  for (const p of ['/app/shop', '/app/login', '/app/profile']) {
    const pg = await req('GET', p);
    check('page:' + p, pg.status === 200 && pg.text.length > 500, 'bytes=' + pg.text.length);
  }
  const shop = await req('GET', '/app/shop');
  const cards = (shop.text.match(/class="product"/g) || []).length;
  check('shop-products', cards >= 12, 'cards=' + cards);
  check('shop-search', shop.text.indexOf('shopSearch') >= 0, '');
  // 8) 业务接口
  const login = await req('POST', '/app/api/login', { username: 'demo_user', password: 'x' });
  check('api/login', login.status === 200 && login.json && login.json.success === true, JSON.stringify(login.json || {}));
  const save = await req('POST', '/app/api/profile/save', { theme: 'dark' });
  check('api/profile/save', save.status === 200 && save.json && save.json.success === true, JSON.stringify(save.json || {}));
  const order = await req('POST', '/app/api/order/query', { page: 1, size: 10 });
  check('api/order/query', order.status === 200 && order.json && order.json.success === true, JSON.stringify(order.json || {}));
  // 9) 专家接口
  const run = await req('POST', '/api/poc/run', { scenarioId: 'expert', endpoint: '/api/parse', payload: '{"a":1}' });
  check('api/poc/run', run.status === 200 && run.json && run.json.rid, 'rid=' + (run.json && run.json.rid));
  // 10) 聚焦参数页面
  const focus = await req('GET', '/app/profile?focus=orderParams');
  check('profile-focus', focus.status === 200 && focus.text.indexOf('focus') >= 0, '');

  const total = rows.length;
  const pass = rows.filter(r => r.ok).length;
  const md = `# FastJSON 靶场 v2 冒烟测试报告\n\n- 时间：${new Date().toISOString()}\n- BASE_URL：${BASE}\n- 结果：**${pass}/${total} 通过**，失败 ${failed}\n\n| 用例 | 结果 | 详情 |\n|---|---|---|\n` +
    rows.map(r => `| ${r.name} | ${r.ok ? '✅ PASS' : '❌ FAIL'} | ${String(r.detail).replace(/\|/g, '\\|')} |`).join('\n') + '\n';
  fs.mkdirSync(path.dirname(REPORT), { recursive: true });
  fs.writeFileSync(REPORT, md, 'utf8');
  console.log('report:', REPORT);
  console.log('SUMMARY ' + pass + '/' + total);
  process.exit(failed === 0 ? 0 : 1);
})().catch(e => { console.error('SMOKE ERROR', e); process.exit(2); });
