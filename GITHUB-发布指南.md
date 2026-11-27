# 用新账号发布到 GitHub

从零开始，全程约 20 分钟。命令在 Git Bash 里执行（Windows 装了 Git 就有）。

---

## 第 0 步：先想好两个名字

| 项目 | 要求 | 建议 |
| --- | --- | --- |
| GitHub 用户名 | 全球唯一，只能用字母数字和连字符 | `zenithmobile` 这类，别用中文 |
| 仓库名 | 建议全小写，用连字符 | `zenith-mobile` |

用户名会出现在网址里，定下来之后改起来麻烦（旧链接会失效）。

---

## 第 1 步：注册账号

1. 打开 <https://github.com/signup>
2. 填邮箱 → 设密码 → 取用户名 → 过一遍人机验证
3. **去邮箱点验证链接**（不验证不能建仓库、不能推送）
4. 登录后到 <https://github.com/settings/emails>，确认邮箱后面显示 **Verified**

> 用 QQ 邮箱可以，但把 `github.com` 加进白名单，验证邮件经常被丢进垃圾箱。

---

## 第 2 步：配置本机的 Git 身份

打开 Git Bash，把名字和邮箱换成你刚注册的：

```bash
git config --global user.name "你的用户名"
git config --global user.email "你的邮箱"
```

**这一步必须做**，否则提交记录里显示的是占位符 `Zenith Mobile`，
GitHub 也不会把这个仓库算到你名下。

原来那几个提交的作者也要一起改过来：

```bash
cd /c/Users/user/WorkBuddy/2026-11-22-20-36-13/ZenithMobile
git rebase --root --exec 'git commit --amend --reset-author --no-edit'
```

执行完 `git log --format='%an <%ae>'` 检查，应该全是你的名字。

---

## 第 3 步：在网页上建空仓库

1. 打开 <https://github.com/new>
2. **Repository name** 填 `zenith-mobile`
3. 选 **Public**（私有仓库别人看不到 Releases）
4. **下面三个勾全部不要勾**：Add a README / Add .gitignore / Choose a license
   —— 仓库里已经有了，勾了会冲突，push 时被拒绝
5. 点 **Create repository**

建完页面会显示一堆命令，先不用管，继续往下。

---

## 第 4 步：生成推送用的令牌

GitHub 从 2021 年起不接受密码推送，必须用 Personal Access Token。

1. 打开 <https://github.com/settings/tokens> → **Generate new token (classic)**
2. Note 填 `zenith-mobile push`
3. Expiration 选 **90 days**（到期再生成一个就行）
4. 勾选 **`repo`** 这一个就够了
5. 拉到最下面 **Generate token**
6. **立刻复制那一串 `ghp_...`** —— 页面关掉就再也看不到了，只能重新生成

把它当成密码看待，不要发到群里、不要写进代码。

---

## 第 5 步：推送

```bash
cd /c/Users/user/WorkBuddy/2026-11-22-20-36-13/ZenithMobile

git branch -M main
git remote add origin https://github.com/你的用户名/zenith-mobile.git
git push -u origin main
```

推送时会弹窗要账号密码：

- **用户名**：填你的 GitHub 用户名
- **密码**：粘贴第 4 步那个 `ghp_...` 令牌（不是登录密码）

看到 `branch 'main' set up to track 'origin/main'` 就成了。

> 如果提示 `remote origin already exists`，说明之前加过：
> `git remote set-url origin https://github.com/你的用户名/zenith-mobile.git`

---

## 第 6 步：发第一个版本

**APK 不要提交进仓库**。它 128 MB，超过 GitHub 单文件 100 MB 的硬限制，
推上去会直接被拒绝，而且仓库会永久变大。正确做法是走 Release 附件。

1. 打 tag 并推上去：

```bash
git tag -a v1.0.2 -m "1.0.2：队列显示改成第几位 / 已进入"
git push origin v1.0.2
```

2. 网页打开 `https://github.com/你的用户名/zenith-mobile/releases/new`
3. **Choose a tag** 选刚推的 `v1.0.2`
4. **Release title** 填 `1.0.2`
5. **Describe this release** 把 README 里 1.0.2 那几条贴进去
6. 把 `Zenith-Mobile-1.0.2-arm64.apk` **拖进** "Attach binaries" 区域，
   等上传完成（128 MB 视网速要一会儿）
7. 点 **Publish release**

发布后的固定下载地址长这样：

```
https://github.com/你的用户名/zenith-mobile/releases/latest
```

这个链接以后每次发新版本都会自动指向最新，**群公告贴这一个就行**，不用每次改。

---

## 第 7 步：改仓库信息

在仓库首页点右上角齿轮 **About**：

- **Description**：`把 ZenithProxy 装进手机，一键启动 Minecraft 代理`
- **Topics**：`minecraft` `proxy` `android` `2b2t` `zenithproxy`
- 勾上 **Releases**、**Issues**（让人能反馈问题）

---

## 第 8 步：把链接填回文档

把 README 顶部那句「安装包在群文件、成品在 Releases」换成实际链接：

```markdown
[![最新版本](https://img.shields.io/github/v/release/你的用户名/zenith-mobile)](https://github.com/你的用户名/zenith-mobile/releases/latest)
```

改完提交：

```bash
git add README.md
git commit -m "docs: 补上 Releases 链接"
git push
```

---

## 以后的每次更新

改代码 → 改版本号（`versionCode` +1、`versionName` 递增）→ 编译 → 提交 → 打 tag → 发 Release：

```bash
# 1. 提交
git add -A
git commit -m "1.0.3：改了什么"
git push

# 2. 打 tag
git tag -a v1.0.3 -m "1.0.3"
git push origin v1.0.3

# 3. 去 releases/new 选 v1.0.3，传新 APK
```

**版本号规则**：`versionCode` 每次必须比上一个大，否则手机上装不上（Android 不允许降级）。
现在是 102，下一个就 103。

---

## 常见卡住的地方

| 现象 | 原因 / 解决 |
| --- | --- |
| `Authentication failed` | 密码位置填了登录密码。要填 `ghp_...` 令牌 |
| `remote: Permission to ... denied` | 令牌没勾 `repo`，或者用户名拼错 |
| `failed to push some refs` | 网页建仓库时勾了 README。先 `git pull --rebase origin main` 再推 |
| `file is 128 MB; exceeds GitHub's limit` | APK 被 `git add` 进去了。用 `git rm --cached 那个文件`，并确认 `.gitignore` 生效 |
| 提交记录里不是自己的头像 | 第 2 步的 `git config` 没设，或者没跑 `rebase --reset-author` |
| 网页上看到 `keystore/` | `.gitignore` 没生效。`git rm -r --cached keystore` 后再提交 |

---

## 别放进仓库的三样东西

| 文件 | 为什么 |
| --- | --- |
| `keystore/zenith.jks` | 签名私钥。泄露 = 别人能签出和你一样的包，覆盖安装你的用户 |
| `local.properties` | 里面有签名口令和本机 SDK 路径 |
| `assets/*.jar`、`assets/runtime/` | 128 MB 二进制，超出单文件限制，且不该进版本历史 |

`.gitignore` 里已经排除了这三类。推之前用 `git status` 再看一眼，
出现 `keystore` 或 `.jar` 就先停下。
