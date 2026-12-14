# 全量功能测试报告

- 时间：2026-12-14T12:13:54.967Z
- BASE_URL：http://<LAB_HOST_1>:7290
- 结果：**34/34**

| 结果 | 用例 | 详情 |
|---|---|---|
| PASS | page:/range | bytes=83884 |
| PASS | api/range/health | {"ok":true,"mode":"range","rangeVersion":"1.2.47","time":1797250433513} |
| PASS | api/range/version | {"v":"1.2.83","lib":"1.2.83"} |
| PASS | knowledge/list | count=30 |
| PASS | knowledge/each-article |  |
| PASS | knowledge/search | hits=4 |
| PASS | knowledge/search-missing-q | status=400 |
| PASS | knowledge/404 | status=404 |
| PASS | knowledge/source | bytes=30119 |
| PASS | knowledge/source-missing | status=400 |
| PASS | poc/run | rid=r1797250434335-228a72c4 verify=success |
| PASS | poc/get-own | status=200 |
| PASS | poc/cross-session-404 | status=404 |
| PASS | poc/invalid-json | status=400 |
| PASS | poc/null-body-400 | status=400 |
| PASS | verify/beacon-invalid-404 | status=404 |
| PASS | verify/beacon-valid | status=200 |
| PASS | verify/output-invalid-404 | status=404 |
| PASS | poc/missing-payload-handled | status=200 |
| PASS | poc/bad-endpoint-handled | status=200 parseStatus=404 |
| PASS | poc/concurrent-10 | ok=10 unique=10 |
| PASS | session/id | sid=3fe2ef96-dea7-4bd2-aad5-9c8f985fbb70 |
| PASS | session/usage | {"sid":"3fe2ef96-dea7-4bd2-aad5-9c8f985fbb70","runs":13,"bytes":0,"bytesMb":0,"maxRuns":20,"maxBytesMb":200,"ttlMinutes":30} |
| PASS | session/writes | {"total":0} |
| PASS | poc/cleanup | {"ok":true} |
| PASS | poc/after-cleanup-404 | status=404 |
| PASS | session/cleanup-runs | {"success":true,"scope":"runs","deletedEntries":12,"detail":{"runs":{"deleted":12,"bytes":0,"ok":true}},"deleteFailures":[],"hasLockedFiles":false,"message":"已清理 12 项（scope=runs）"} |
| PASS | session/usage-after-clean | {"sid":"3fe2ef96-dea7-4bd2-aad5-9c8f985fbb70","runs":0,"bytes":0,"bytesMb":0,"maxRuns":20,"maxBytesMb":200,"ttlMinutes":30} |
| PASS | runtime/list | switchEnabled=true |
| PASS | range/versions | n=5 |
| PASS | static:/range/dep-tool.js | bytes=8826 |
| PASS | static:/range/wallpaper-fx.js | bytes=5517 |
| PASS | api/404 | status=404 |
| PASS | api/405 | status=405 |