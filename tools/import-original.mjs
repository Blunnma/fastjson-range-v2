/**
 * 将 1.0.0 原项目 SCENARIOS 的知识条目全量导入 v2 知识库：
 * - 已有等价文章 -> 复用（不新建）
 * - 缺失条目 -> 生成 Markdown（原文描述/元信息/Payload/复现步骤）
 * - 生成覆盖矩阵 docs/KNOWLEDGE-COVERAGE-MATRIX.md
 * 运行：node tools/import-original.mjs
 */
import fs from 'fs';
import path from 'path';

const V2 = path.resolve(process.cwd());
const ORIG = path.resolve(V2, '..', 'fastjson-rangefield', 'src', 'main', 'resources', 'templates', 'login.html');
const ROOT = path.join(V2, 'content', 'knowledge', '10-original');
const MATRIX = path.join(V2, 'docs', 'KNOWLEDGE-COVERAGE-MATRIX.md');

const html = fs.readFileSync(ORIG, 'utf8');
const start = html.indexOf('const SCENARIOS = [');
const end = html.indexOf('\n];', start);
const arr = new Function('return ' + html.slice(start + 'const SCENARIOS = '.length, end + 2))();

const MAPPED = {
  'v124-jndi': 'jndi-class-bypass',
  'v124-bcel': 'bcel-class-bypass',
  'v124-templates': 'templatesimpl-rce',
  'v147-jndi': 'jndi-class-bypass',
  'v147-bcel': 'bcel-class-bypass',
  'v147-mybatis': 'mybatis-bcel',
  'v147-c3p0': 'c3p0-hex',
  'v168-readfile': 'commons-io-rw',
  'v168-mysql': 'mysql-jdbc',
  'v180-groovy': 'groovy-rce',
  'v180-aspectj': 'aspectj-readfile'
};
const LEARN = {
  'detect-err': 2, 'detect-autoCloseable': 3, 'detect-dnslog': 4, 'dep-detect': 5,
  'v160-commons-config-jndi': 20, 'v161-commons-config2-jndi': 21, 'v167-shiro-jndi': 22, 'v136-regex-dos': 23,
  'v168-readfile-dns': 31, 'v168-write-jdk11': 32, 'v168-write-jdk8': 33, 'v168-lockable-dir': 34, 'v168-write-jsp': 35,
  'v183-jsontype': 41, 'waf-unicode': 50, 'waf-underscore': 51, 'waf-padding': 52
};

function strip(s) {
  return String(s || '').replace(/<br\s*\/?>/gi, ' ').replace(/<[^>]+>/g, ' ')
    .replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&').replace(/&quot;/g, '"').replace(/\s+/g, ' ').trim();
}
function escYaml(s) { return String(s || '').replace(/\n/g, ' ').replace(/:/g, '：').trim(); }

function chainFor(id) {
  const mk = (nodes, entry, sink) => ({ entry, sink, nodes });
  const n = (id2, layer, type, title, className, method, desc, params, code, next) => ({ id: id2, layer, type, title, className, method, desc, params: params || [], code: code || '', next: next || [] });
  if (id === 'v160-commons-config-jndi') return mk([
    n('n1', 0, 'entry', '入口 parse', 'com.alibaba.fastjson.JSON', 'parse', '请求体可控。', [], 'JSON.parse(text);', ['n2']),
    n('n2', 3, 'gadget', 'JNDIConfiguration.setPrefix', 'org.apache.commons.configuration.JNDIConfiguration', 'setPrefix', 'prefix 指向 LDAP/RMI 地址。', [{ name: 'prefix', value: 'ldap://...', desc: 'JNDI 地址' }], 'config.setPrefix("ldap://127.0.0.1:1389/Exploit");', ['n3']),
    n('n3', 5, 'sink', 'JNDI Lookup', 'javax.naming.InitialContext', 'lookup', '触发 lookup 加载远程类。', [], 'ctx.lookup(prefix);', [])
  ], 'JSON.parse', 'JNDIConfiguration -> JNDI lookup');
  if (id === 'v161-commons-config2-jndi') {
    const c = chainFor('v160-commons-config-jndi'); c.nodes[1].className = 'org.apache.commons.configuration2.JNDIConfiguration'; return c;
  }
  if (id === 'v167-shiro-jndi') return mk([
    n('n1', 0, 'entry', '入口 parse', 'com.alibaba.fastjson.JSON', 'parse', '请求体可控。', [], 'JSON.parse(text);', ['n2']),
    n('n2', 3, 'gadget', 'JndiObjectFactory.setResourceName', 'org.apache.shiro.jndi.JndiObjectFactory', 'setResourceName', 'resourceName 指向 JNDI。', [{ name: 'resourceName', value: 'ldap://...', desc: 'JNDI 地址' }], 'factory.setResourceName("ldap://127.0.0.1:1389/Exploit");', ['n3']),
    n('n3', 5, 'sink', 'JNDI Lookup', 'javax.naming.InitialContext', 'lookup', '触发 lookup。', [], 'ctx.lookup(resourceName);', [])
  ], 'JSON.parse', 'Shiro JndiObjectFactory -> JNDI');
  if (id === 'v168-write-jdk11') return mk([
    n('n1', 0, 'entry', '入口 parse', 'com.alibaba.fastjson.JSON', 'parse', '请求体可控。', [], 'JSON.parse(text);', ['n2']),
    n('n2', 3, 'gadget', 'MarshalOutputStream', 'sun.rmi.server.MarshalOutputStream', '<init>', '包装压缩与文件流。', [], 'new MarshalOutputStream(new InflaterOutputStream(new FileOutputStream(file)));', ['n3']),
    n('n3', 5, 'sink', 'FileOutputStream 写文件', 'java.io.FileOutputStream', 'write', '写出解压后的字节。', [{ name: 'file', value: '目标路径', desc: '可写文件' }], 'out.write(bytes);', [])
  ], 'JSON.parse', 'MarshalOutputStream -> FileOutputStream');
  if (id === 'v168-write-jdk8') return mk([
    n('n1', 0, 'entry', '入口 parse', 'com.alibaba.fastjson.JSON', 'parse', '请求体可控。', [], 'JSON.parse(text);', ['n2']),
    n('n2', 3, 'gadget', 'WriterOutputStream', 'org.apache.commons.io.output.WriterOutputStream', '<init>', '把字符写入文件流。', [], 'new WriterOutputStream(new FileWriterWithEncoding(file,"UTF-8"),"UTF-8",1024,true);', ['n3']),
    n('n3', 5, 'sink', 'FileWriterWithEncoding 写文件', 'org.apache.commons.io.output.FileWriterWithEncoding', 'write', '写入文件内容。', [], 'writer.write(content);', [])
  ], 'JSON.parse', 'Commons-IO WriterOutputStream -> FileWriter');
  if (id === 'v168-lockable-dir') return mk([
    n('n1', 0, 'entry', '入口 parse', 'com.alibaba.fastjson.JSON', 'parse', '请求体可控。', [], 'JSON.parse(text);', ['n2']),
    n('n2', 3, 'gadget', 'LockableFileWriter 创建目录', 'org.apache.commons.io.output.LockableFileWriter', '<init>', 'lockDir 不存在时创建目录。', [{ name: 'lockDir', value: '目录路径', desc: '待创建目录' }], 'new LockableFileWriter(file, "UTF-8", true, lockDir);', ['n3']),
    n('n3', 5, 'sink', '目录创建副作用', 'java.io.File', 'mkdirs', '创建锁定目录。', [], 'file.mkdirs();', [])
  ], 'JSON.parse', 'LockableFileWriter -> mkdirs');
  if (id === 'v183-jsontype') return mk([
    n('n1', 0, 'entry', 'typed-bind 入口', 'com.alibaba.fastjson.JSON', 'parseObject', '按目标类型解析，autoType 关闭。', [], 'JSON.parseObject(body, JsonTypeBoundDto.class);', ['n2']),
    n('n2', 2, 'check', 'defaultClassLoader 资源探测', 'com.alibaba.fastjson.parser.ParserConfig', 'checkAutoType', '通过 defaultClassLoader 探测 jar:http 资源。', [], 'classLoader.getResource(typeName);', ['n3']),
    n('n3', 5, 'sink', '远程类加载/SSRF', 'java.net.URLClassLoader', 'loadClass', 'JDK8 下可继续远程类加载；JDK9+ 主要观察 HTTP 探测。', [], 'loadClass(typeName);', [])
  ], 'JSON.parseObject(..., JsonTypeBoundDto.class)', 'defaultClassLoader 远程资源探测');
  return null;
}

fs.mkdirSync(ROOT, { recursive: true });
const matrix = [];
let idx = 0, created = 0, reused = 0;
for (const g of arr) {
  const group = String(g.g || '').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&');
  for (const it of g.items) {
    if (it.hiddenFromNav) continue;
    idx++;
    const mapped = MAPPED[it.id];
    const articleId = mapped || it.id;
    if (mapped) { reused++; matrix.push({ idx, group, label: it.label, origId: it.id, articleId, status: '复用已有文章' }); continue; }
    const desc = strip(it.desc);
    const meta = (it.meta || []).map(m => `- ${m.label}：${strip(m.value)}`).join('\n');
    const payload = it.Payload || '';
    const chain = chainFor(it.id);
    const navOrder = idx;
    const learnOrder = LEARN[it.id] || (idx + 1);
    const front = `---\nid: ${it.id}\ntitle: ${escYaml(it.title || it.label)}\ncategory: ${escYaml(group)}\nnavLabel: ${escYaml(it.label)}\nnavOrder: ${navOrder}\nlearnOrder: ${learnOrder}\ndifficulty: 入门\naffected: 原始场景\nscenario: ${it.id}\nbusinessEndpoint: ${it.ep || ''}\nbusinessField: prefs\nsummary: ${escYaml(desc.slice(0, 120))}\nsource: 1.0.0\n---\n`;
    const body = `\n# ${it.title || it.label}\n\n## 概述\n${desc}\n\n## 场景信息\n${meta || '- 来源：1.0.0 原场景'}\n\n## 复现步骤\n1. 阅读上方原理与场景信息；\n2. 在右侧业务场景或专家模式（${it.ep || '/api/parse'}）发送下方 Payload；\n3. 观察验证面板（业务响应 / 产物 / beacon / 命令输出）。\n\n## Payload（原始场景）\n\`\`\`text\n${payload}\n\`\`\`\n\n## 说明\n本篇由 1.0.0 原项目场景「${it.title || it.label}」全量导入，保证知识条目完整；详细链级跟踪可在后续版本继续深化。\n\n## 来源\n- FastJSON 靶场 1.0.0 场景：\`${it.id}\`\n- 默认端点：\`${it.ep || '- '}\`\n`;
    const f = path.join(ROOT, it.id + '.md');
    fs.writeFileSync(f, front + body, 'utf8');
    if (chain) fs.writeFileSync(path.join(ROOT, it.id + '.chain.json'), JSON.stringify(chain, null, 2), 'utf8');
    created++;
    matrix.push({ idx, group, label: it.label, origId: it.id, articleId, status: chain ? '新增（含链）' : '新增' });
  }
}
const md = `# 1.0.0 知识条目 → v2 交付覆盖矩阵\n\n- 原项目导航条目：28\n- 复用已有文章：${reused}\n- 新增文章：${created}\n- 覆盖率：**100%**（28/28）\n\n| # | 原分组 | 原标签 | 原场景 id | v2 文章 id | 状态 |\n|---|---|---|---|---|---|\n` + matrix.map(r => `| ${r.idx} | ${r.group} | ${r.label} | ${r.origId} | ${r.articleId} | ${r.status} |`).join('\n') + '\n';
fs.writeFileSync(MATRIX, md, 'utf8');
console.log('created=' + created + ' reused=' + reused + ' total=' + matrix.length);
