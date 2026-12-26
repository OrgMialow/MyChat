# mychat — tt.natity.org/mychat/

免登录的私密留言 / 即时聊天：访客打开页面就能给站长发消息，看不到其他访客；站长用独立密钥进入工作台，按设备识别每位访客并分别回复。支持**双向撤回，撤回后服务器物理删除**。

## 功能

- **免登录**：访客无需注册，打开 `/mychat/` 即可聊天。
- **只能和站长聊**：每个访客只进入自己与站长的会话，访客之间完全隔离。
- **设备识别**：优先 HttpOnly Cookie + localStorage 设备令牌；清除后按浏览器指纹（Canvas / WebGL / 屏幕 / 时区 / UA 等）回退识别为同一台设备，并在站长端记录访问次数、IP、设备信息与访问历史。
- **站长工作台** `/mychat/admin`：访客列表、未读、在线状态、搜索/筛选、回复、改备注、屏蔽、设备记录。
- **双向撤回**：访客可撤回自己的消息，站长可撤回任意消息；撤回会删除 SQLite 行、清理空闲页并截断 WAL，双方页面通过撤回事件同步移除，重新加载也不会出现。
- **安全与私密**：
  - HTTPS 传输（Nginx TLS）；
  - 消息正文使用 **AES-256-GCM** 加密后写入 SQLite（密钥只放 `/etc/mychat.env`，不进数据库）；
  - 设备令牌只存 SHA-256 摘要，不存明文；
  - 站长密钥通过请求头 `X-Owner-Key` 校验，放在工作台链接的 `#` 片段中，不会发送到服务器日志；
  - 无第三方脚本、无广告、无日志记录消息内容；`/mychat/` 关闭 Nginx access log；
  - 发送频率限制、内容长度限制、输入转义。

> 说明：这是「HTTPS + 服务端加密存储」模型，不是端到端加密（站长工作台需要通过服务端读取消息来回复）。

## 文件

- `server.py`：纯 Python 标准库 + `cryptography`（AES-GCM）；SQLite 存储。
- `web/index.html`、`web/visitor.js`、`web/style.css`：访客页面。
- `web/admin.html`、`web/admin.js`：站长工作台。
- `deploy/mychat.service`：systemd 单元。
- `deploy/nginx-mychat.conf`：Nginx 反代与安全头片段。
- `tests/test_mychat.py`：端到端测试（隔离、指纹识别、加密存储、双向撤回、物理清理、权限校验）。

## 环境变量

| 变量 | 说明 |
|---|---|
| `MYCHAT_HOST` | 默认 `127.0.0.1` |
| `MYCHAT_PORT` | 默认 `8012` |
| `MYCHAT_DB` | 默认 `./mychat.db` |
| `MYCHAT_OWNER_KEY` | 必填，站长工作台密钥（≥16 位） |
| `MYCHAT_MSG_KEY` | 必填，32 字节 AES-256 密钥的 base64url 编码 |
| `MYCHAT_TRUST_PROXY` | 默认 `1`，读取 Nginx 的 `X-Real-IP` |

## 本地运行测试

```bash
export MYCHAT_OWNER_KEY="test-owner-key-0123456789abcdef"
export MYCHAT_MSG_KEY="$(python3 -c 'import base64;print(base64.urlsafe_b64encode(b"k"*32).decode())')"
python3 tests/test_mychat.py
```

## 生产部署

1. 复制 `server.py` 到 `/opt/mychat/server.py`，`web/` 到 `/var/www/tiutiu/mychat/`。
2. 创建 `/var/lib/mychat`（属主 `www-data`）。
3. 写入 `/etc/mychat.env`（权限 600）包含 `MYCHAT_OWNER_KEY` 与 `MYCHAT_MSG_KEY`。
4. 安装 `deploy/mychat.service` 到 `/etc/systemd/system/`，`systemctl enable --now mychat`。
5. 将 `deploy/nginx-mychat.conf` 内容插入 `tt.natity.org` 的 server 块（HTTP/HTTPS 都可），`nginx -t && systemctl reload nginx`。

## 撤回实现细节

- `POST /mychat/api/recall`：访客撤回自己的消息（校验 token + 消息归属）。
- `POST /mychat/api/owner/recall`：站长撤回任意消息（校验 `X-Owner-Key`）。
- 撤回事务：`DELETE FROM messages` → 写入仅含 `message_id / 操作方 / 时间` 的撤回事件（不含正文）→ `PRAGMA secure_delete=ON` → `wal_checkpoint(TRUNCATE)` → `VACUUM` → 再次截断 WAL。
- 增量轮询带 `after_event` 游标拿撤回事件，双方页面即时移除；完整重载只返回仍然存在的消息。