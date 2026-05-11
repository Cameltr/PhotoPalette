# GitHub 同步说明

当前本地仓库已经完成首次提交。

## 本地仓库状态

```bash
git log --oneline -1
```

当前提交：

```text
bbdb656 Initial Android v0.1 prototype
```

## 创建 GitHub 仓库并推送

如果本机已安装并登录 GitHub CLI：

```bash
gh repo create photopalette --private --source=. --remote=origin --push
```

如果已在 GitHub 网页上创建空仓库，例如 `OWNER/photopalette`：

```bash
git remote add origin git@github.com:OWNER/photopalette.git
git branch -M main
git push -u origin main
```

也可以使用 HTTPS：

```bash
git remote add origin https://github.com/OWNER/photopalette.git
git branch -M main
git push -u origin main
```

## 当前限制

当前环境没有可用的 `gh` CLI；已安装的 GitHub 插件只提供已有仓库的文件、分支、PR、Issue 操作，没有新建仓库接口。因此需要提供一个已存在的 GitHub 仓库地址，或在本机安装并登录 `gh` 后再执行创建与推送。
