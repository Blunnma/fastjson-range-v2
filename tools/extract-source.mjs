/**
 * 依赖类真实 Java 源码抽取（CFR 反编译，输出 .java 源码而不是 javap 字节码）
 *
 * 产物：content/chain/code/<ClassName>.java + index.json
 * 运行：node tools/extract-source.mjs
 *
 * 关键点：
 * - 用 CFR 0.152（poc-temp/tools/cfr-0.152.jar）反编译为真实 Java 源码
 * - fastjson 类从本地 maven 仓库对应版本 jar 抽取
 * - JDK 类从 rt.jar 抽取
 * - 其它依赖类从本地 maven 仓库按 artifact 查找
 * - 找不到 jar 的类跳过，不生成 javap 字节码（避免把字节码当源码展示）
 */
import fs from 'fs';
import path from 'path';
import { execFileSync } from 'child_process';

const ROOT = path.resolve(process.cwd());
const OUT = path.join(ROOT, 'content', 'chain', 'code');
const REPO = path.resolve(ROOT, '..', 'fastjson-rangefield', 'poc-temp', 'maven-repo');
const JAVA_HOME = process.env.JAVA_HOME || '<JDK8_HOME>';
const JAVA = path.join(JAVA_HOME, 'bin', process.platform === 'win32' ? 'java.exe' : 'java');
const JAR = path.join(JAVA_HOME, 'bin', process.platform === 'win32' ? 'jar.exe' : 'jar');
const RT_JAR = path.join(JAVA_HOME, 'jre', 'lib', 'rt.jar');
const CFR = process.env.CFR_JAR || path.join(ROOT, 'poc-temp', 'tools', 'cfr-0.152.jar');
const TMP = path.join(ROOT, 'poc-temp', 'decompile-tmp');

if (!fs.existsSync(CFR)) {
  console.error('CFR not found: ' + CFR);
  process.exit(1);
}
fs.mkdirSync(OUT, { recursive: true });
fs.mkdirSync(TMP, { recursive: true });

function fjJar(version) {
  return path.join(REPO, 'com', 'alibaba', 'fastjson', version, `fastjson-${version}.jar`);
}

function findJar(groupPath, artifactPrefix) {
  const base = path.join(REPO, ...groupPath.split('.'));
  if (!fs.existsSync(base)) return '';
  const stack = [base];
  const hits = [];
  while (stack.length) {
    const d = stack.pop();
    for (const f of fs.readdirSync(d)) {
      const p = path.join(d, f);
      const st = fs.statSync(p);
      if (st.isDirectory()) stack.push(p);
      else if (f.startsWith(artifactPrefix) && f.endsWith('.jar') && !f.endsWith('-sources.jar')) hits.push(p);
    }
  }
  hits.sort((a, b) => b.length - a.length);
  return hits[0] || '';
}

const targets = [
  // fastjson 核心
  { className: 'com.alibaba.fastjson.JSON', jar: fjJar('1.2.47') },
  { className: 'com.alibaba.fastjson.parser.ParserConfig', jar: fjJar('1.2.47') },
  { className: 'com.alibaba.fastjson.parser.DefaultJSONParser', jar: fjJar('1.2.47') },
  { className: 'com.alibaba.fastjson.JSONObject', jar: fjJar('1.2.47') },
  { className: 'com.alibaba.fastjson.parser.deserializer.JavaBeanDeserializer', jar: fjJar('1.2.47') },
  // JDK
  { className: 'com.sun.rowset.JdbcRowSetImpl', jar: RT_JAR },
  { className: 'javax.naming.InitialContext', jar: RT_JAR },
  { className: 'java.lang.Class', jar: RT_JAR },
  { className: 'java.lang.Character', jar: RT_JAR },
  { className: 'java.lang.Exception', jar: RT_JAR },
  { className: 'java.lang.String', jar: RT_JAR },
  { className: 'java.net.Inet4Address', jar: RT_JAR },
  { className: 'java.io.File', jar: RT_JAR },
  { className: 'java.io.FileOutputStream', jar: RT_JAR },
  { className: 'java.net.URLClassLoader', jar: RT_JAR },
  { className: 'jdk.nashorn.api.scripting.URLReader', jar: RT_JAR },
  { className: 'sun.rmi.server.MarshalOutputStream', jar: RT_JAR },
  { className: 'com.sun.org.apache.bcel.internal.util.ClassLoader', jar: RT_JAR },
  { className: 'com.sun.org.apache.xalan.internal.xsltc.trax.TemplatesImpl', jar: RT_JAR },
  // 第三方依赖
  { className: 'org.apache.commons.io.input.BOMInputStream', jar: findJar('commons-io.commons-io', 'commons-io-') },
  { className: 'org.apache.commons.io.input.ReaderInputStream', jar: findJar('commons-io.commons-io', 'commons-io-') },
  { className: 'org.apache.commons.io.output.WriterOutputStream', jar: findJar('commons-io.commons-io', 'commons-io-') },
  { className: 'org.apache.commons.io.output.FileWriterWithEncoding', jar: findJar('commons-io.commons-io', 'commons-io-') },
  { className: 'org.apache.commons.io.output.LockableFileWriter', jar: findJar('commons-io.commons-io', 'commons-io-') },
  { className: 'org.apache.tomcat.dbcp.dbcp2.BasicDataSource', jar: findJar('org.apache.tomcat', 'tomcat-dbcp') },
  { className: 'org.apache.ibatis.datasource.unpooled.UnpooledDataSource', jar: findJar('org.mybatis', 'mybatis-') },
  { className: 'org.apache.commons.collections.functors.InvokerTransformer', jar: findJar('commons-collections.commons-collections', 'commons-collections-') },
  { className: 'com.mchange.v2.c3p0.WrapperConnectionPoolDataSource', jar: findJar('com.mchange.c3p0', 'c3p0-') },
  { className: 'org.apache.shiro.jndi.JndiObjectFactory', jar: findJar('org.apache.shiro', 'shiro-') },
  { className: 'org.apache.commons.configuration.JNDIConfiguration', jar: findJar('commons-configuration.commons-configuration', 'commons-configuration-') },
  { className: 'org.apache.commons.configuration2.JNDIConfiguration', jar: findJar('org.apache.commons.commons-configuration2', 'commons-configuration2-') },
  { className: 'org.codehaus.groovy.control.CompilerConfiguration', jar: findJar('org.codehaus.groovy', 'groovy-') }
];

function extractClass(jarPath, className) {
  const entry = className.replace(/\./g, '/') + '.class';
  const dest = path.join(TMP, entry);
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  try {
    execFileSync(JAR, ['xf', jarPath, entry], { cwd: TMP, stdio: 'pipe' });
  } catch (e) {
    return null;
  }
  return fs.existsSync(dest) ? dest : null;
}

const index = [];
for (const t of targets) {
  const safe = t.className.replace(/[^a-zA-Z0-9._-]/g, '_');
  const file = path.join(OUT, safe + '.java');
  if (!t.jar || !fs.existsSync(t.jar)) {
    console.log('skip (no jar)', t.className, t.jar || '(empty)');
    continue;
  }
  const cls = extractClass(t.jar, t.className);
  if (!cls) {
    console.log('skip (no class)', t.className);
    continue;
  }
  let src = '';
  try {
    src = execFileSync(JAVA, ['-jar', CFR, cls, '--comments', 'false', '--hideutf', 'false'], {
      encoding: 'utf8', maxBuffer: 64 * 1024 * 1024
    });
  } catch (e) {
    console.log('cfr failed', t.className, e.message.slice(0, 80));
    continue;
  }
  // 去掉 CFR 头部注释，保留纯源码
  src = src.replace(/^\/\*\r?\n \* Decompiled with CFR[\s\S]*?\*\/\r?\n/gm, '');
  src = src.replace(/\r\n/g, '\n').trim() + '\n';
  fs.writeFileSync(file, src, 'utf8');
  index.push({
    className: t.className,
    jar: path.basename(t.jar),
    file: path.relative(ROOT, file).replace(/\\/g, '/'),
    mode: 'cfr-java',
    bytes: Buffer.byteLength(src)
  });
  console.log('decompiled', t.className, src.length);
}

fs.writeFileSync(path.join(OUT, 'index.json'), JSON.stringify(index, null, 2), 'utf8');
console.log('done', index.length, '/', targets.length);
