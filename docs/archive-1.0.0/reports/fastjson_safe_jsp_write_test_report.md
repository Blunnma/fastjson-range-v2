# Fastjson JSP 无害写入功能性测试记录

测试范围：仅验证可写文件版本能否将无害 HelloWorld/marker 文本写入当前应用可解析 JSP 路径，并通过 HTTP 访问输出。未写入 webshell、命令执行或其他危险 JSP 逻辑。

知识库参考：
- FastJsonParty-main/FastJson1268写文件RCE探究.md：写入 JSP 文件需要找到 Tomcat Web 根目录；Commons-IO 写文件链在实际 Web 环境中需注意 WriterOutputStream 的 charset/charsetName 差异。
- FastJsonParty-main/1268-writefile-jsp/write-up.md：JSP 写入场景使用 ReaderInputStream + CharSequenceReader + WriterOutputStream + FileWriterWithEncoding + TeeInputStream 链。

本靶场适配：
- JSP docBase: poc-temp/webroot
- JSP HTTP 路径: /jsp-safe/hello.jsp
- 只精确映射 hello.jsp 给 Jasper 解析。

## 1.2.47 / JDK8

- Payload: poc-temp/payloads/safe-jsp-write-1247-template-copy.json
- 写入目标: poc-temp/webroot/jsp-safe/hello.jsp
- marker: FASTJSON_SAFE_JSP_WRITE_1247
- /api/parse: success=true
- file-status: exists=true, size=8192, markerFound=true
- GET /jsp-safe/hello.jsp: HTTP 200, body contains FASTJSON_SAFE_JSP_WRITE_1247
- 结论：通过

## 1.2.68 / JDK8

- Payload: poc-temp/payloads/safe-jsp-write-1268-template-copy.json
- 写入目标: poc-temp/webroot/jsp-safe/hello.jsp
- marker: FASTJSON_SAFE_JSP_WRITE_1268
- /api/parse: success=true
- file-status: exists=true, size=8192, markerFound=true
- GET /jsp-safe/hello.jsp: HTTP 200, body contains FASTJSON_SAFE_JSP_WRITE_1268
- /api/tools/http-check: statusCode=200, markerFound=true
- 结论：通过

## 说明

1. 1.2.24 不属于当前 Commons-IO 写文件链点亮范围；本次未作为可写文件版本测试。
2. 为避免危险 JSP 逻辑，本次写入内容采用静态 marker 文本；JSP 由 /jsp-safe/hello.jsp 精确映射交给 Jasper 处理，返回 200 说明该路径可被当前应用解析/输出。
3. 直接构造 JSP scriptlet 内容时，FastjsonParty 的 java.lang.String 特殊写法对双引号、花括号等字符较敏感；最终采用已验证写文件模板，只替换路径和 marker，保证链路稳定。
