# 知识库内容目录

## 结构
```
content/
  knowledge/<分类目录>/<id>.md            文章（Front Matter + Markdown）
  knowledge/<分类目录>/<id>.chain.json    调用链数据（nodes/edges，节点带 code/params/versionNotes）
  knowledge-en/<分类目录>/<id>.md        英文版文章（结构与中文版一致，/api/knowledge?lang=en 使用）
  knowledge-en/<分类目录>/<id>.chain.json 英文版调用链数据
  chain/code/<ClassName>.txt              真实源码/字节码（tools/extract-source.mjs 生成）
  chain/code/index.json                   抽取索引
  generate.mjs                            全量文章 + 链数据生成器
```

## Front Matter 字段
`id,title,category,difficulty,affected,dependencies,scenario,businessEndpoint,businessField,summary`

## 生成与校验
```bash
node content/generate.mjs          # 重新生成全部文章与 chain.json
node tools/extract-source.mjs     # 抽取真实源码/字节码（javap 或 CFR）
# 校验：GET /api/knowledge/validate  → 返回 []
```

## 注意
- `chain.json` 的 `code` 是教学代码片段，`/api/knowledge/source` 返回的是反编译/字节码，二者互补。
- 版本范围需按实测矩阵维护；payload 中 `<BASE64_BYTECODE>` 等为占位符，实际使用时替换。
- 文章内容参考 FastJsonParty 同名项目与官方公告，逐条复核后再作为“已确认”。
