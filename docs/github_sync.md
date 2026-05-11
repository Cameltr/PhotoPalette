# GitHub 同步说明

当前本地仓库已经完成提交，并已将提交作者邮箱改为 GitHub noreply。

## 本地仓库状态

```bash
git log --oneline -1
```

当前提交：

```text
eefcbbb Preserve photo ratio and read EXIF metadata
```

## 创建 GitHub 仓库并推送

如果本机已安装并登录 GitHub CLI：

```bash
gh repo create photopalette --private --source=. --remote=origin --push
```

当前远端仓库：

```text
git@github.com:Cameltr/PhotoPalette.git
```

如果需要重新配置远端：

```bash
git remote set-url origin git@github.com:Cameltr/PhotoPalette.git
git branch -M main
git push -u origin main
```

也可以使用 HTTPS，但需要先配置 GitHub token 或登录 GitHub CLI：

```bash
git remote set-url origin https://github.com/Cameltr/PhotoPalette.git
git branch -M main
git push -u origin main
```

## 当前限制

当前环境没有可用的 `gh` CLI；GitHub 插件可以读取仓库，但 contents 写入接口返回 403。SSH 推送需要把本机个人 SSH 公钥添加到 GitHub。
