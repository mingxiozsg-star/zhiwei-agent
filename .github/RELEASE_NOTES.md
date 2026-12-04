## 中文

v1.9.3 只做了一件事：**让 AI 在调错工具时，知道自己在哪一步错了**。

以前工具调用失败，AI 收到的是两句废话之一：「工具执行失败：xxx」，或者干脆什么都没拿到。它不知道是参数名写错了、路径空着、还是 JSON 少了个引号，只能拿同样的参数反复撞，撞到轮次上限为止。这轮加了一层参数契约，把所有「它本可以自己改对」的错，翻译成它看得懂的话。

### 更新要点

- **参数解析不再静默**。以前传入的 JSON 解析失败，会被悄悄换成一个空对象，AI 以为工具没反应；现在直接把原因还给它——「参数不是合法 JSON（未预期的结束），检查引号是否闭合、是否有多余逗号」。
- **缺字段一次说全**。缺一个补一个再试一次，是最浪费轮次的循环。现在一次列出全部缺失字段。
- **路径类工具前置拦截**。`read_file` / `write_file` / `append_file` / `make_dir` / `delete_path` / `file_info` 在真正读写之前就检查路径是否为空，并附上「相对路径按工作区解析，例如 notes/a.md」的示例。`move_path` / `copy_path` 分别校验 `from` 与 `to`，先报 `from` 的问题，不让你改两遍。
- **高频工具同样有检查**。`shell` 的 `command`、`search` 的 `query`、`fetch` / `open_url` 的 `url` 空着都会当场说明。
- **整数字段兼容字符串**。模型常把 `percent` 写成 `"50"`，以前直接掉进默认值，现在能识别，实在转不了才报错。

### 影响范围

以上检查全部发生在执行之前。参数不合格就直接返回说明，不会白跑一次磁盘 IO，也不会真的删掉不该删的东西。

工具行为、数量、权限范围均未变化；包名与签名证书不变，可直接覆盖安装。

### 下载

https://github.com/mingxiozsg-star/zhiwei-agent/releases

官方 QQ 群：1131325287

---

## English

v1.9.3 does exactly one thing: **when the AI calls a tool wrong, it now knows which part was wrong.**

Previously a failed tool call produced one of two useless messages — "tool failed: xxx", or nothing at all. The model could not tell whether the parameter name was wrong, the path was empty, or the JSON was missing a quote, so it retried the same arguments until it hit the turn limit. This release adds an argument contract layer that turns every self-correctable mistake into something the model can actually act on.

### What changed

- **Argument parsing is no longer silent.** Previously a malformed JSON payload was quietly replaced with an empty object, leaving the AI convinced the tool had done nothing. The reason is now returned verbatim: "arguments are not valid JSON (unexpected end) — check for unclosed quotes or trailing commas."
- **Missing fields are reported all at once.** Filling one gap, retrying, then discovering the next one is the most expensive loop there is. All missing fields are listed in a single response.
- **Path tools validate before touching disk.** `read_file`, `write_file`, `append_file`, `make_dir`, `delete_path` and `file_info` check for empty paths up front, with an example attached ("relative paths resolve inside the workspace, e.g. notes/a.md"). `move_path` and `copy_path` validate `from` and `to` separately, reporting `from` first so you never fix the same call twice.
- **High-frequency tools are covered too.** An empty `command` for `shell`, `query` for `search`, or `url` for `fetch` / `open_url` is caught immediately.
- **Integer fields accept numeric strings.** Models routinely send `"50"` instead of `50` for `percent`; that now parses correctly instead of silently falling back to the default.

### Scope

All checks run before execution. A bad call returns an explanation instead of performing disk IO or deleting something it should not have.

Tool behaviour, tool count and permission scope are unchanged. Package name and signing certificate are unchanged, so this installs over the previous version.

### Download

https://github.com/mingxiozsg-star/zhiwei-agent/releases

Official QQ group: 1131325287
