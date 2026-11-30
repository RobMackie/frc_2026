# How to use Git in this repo

## Use Windows Git, even from WSL

This repo lives on the Windows drive. Use **`git.exe`** (Git for Windows), not
WSL's `git`, so that VS Code, PowerShell, and WSL all share one configuration
and one line-ending behavior.

```bash
cd /mnt/c/Users/rob.mackie/Documents/frc_2026
git.exe status
git.exe log --oneline
```

Tip: `alias g=git.exe` in WSL. Pipe output through `tr -d '\r'` if grepping.

## Line endings

- `.gitattributes` stores text as LF in the repo. Git for Windows has
  `core.autocrlf=true` (system config), so files check out as CRLF on Windows.
- `gradlew` is forced LF (it breaks otherwise); `*.bat` is forced CRLF.
- Warnings like "LF will be replaced by CRLF" are expected and harmless.

## Commit messages from WSL

Write the message to a file, then pass a **Windows** path:

```bash
git.exe commit -F "$(wslpath -w /path/to/msg.txt)"
```

## Authentication: fine-grained token, this repo only

We don't use Git Credential Manager (shared laptop). Instead:

1. On GitHub: Settings → Developer settings → Personal access tokens →
   **Fine-grained tokens** → Generate.
   - Repository access: **Only select repositories → frc_2026**
   - Permissions → Repository → **Contents: Read and write** (Metadata: read is automatic)
   - Expiration: ~90 days
2. Save it in WSL (never paste it into chat or commit it):
   ```bash
   mkdir -p ~/.secrets && chmod 700 ~/.secrets
   vim ~/.secrets/frc_2026.token       # paste the token, :wq
   chmod 600 ~/.secrets/frc_2026.token
   ```
3. A small WSL helper script answers Git's credential request. It's not in the
   repo, and the token is read at push time and never stored in Git's config.
   `~/.secrets/frc_2026-credential.sh` (chmod 700):
   ```bash
   #!/bin/bash
   [ "$1" = get ] || exit 0
   cat >/dev/null   # consume the request Git sends on stdin
   echo "username=x-access-token"
   echo "password=$(cat "$HOME/.secrets/frc_2026.token")"
   ```
4. Point **this repo only** at it (verified working 2026-11-29):
   ```bash
   cd /mnt/c/Users/rob.mackie/Documents/frc_2026
   git.exe config --local credential.helper ""      # empty entry = ignore the system-wide 'manager' (GCM)
   git.exe config --local --add credential.helper "!MSYS_NO_PATHCONV=1 wsl.exe -e bash /home/rmackie/.secrets/frc_2026-credential.sh"
   git.exe config --local credential.useHttpPath true
   ```
   Check: `git.exe config --show-origin --get-all credential.helper` should list
   the system `manager`, then an empty `.git/config` entry, then ours.
   Test without changing anything: `GIT_TERMINAL_PROMPT=0 git.exe ls-remote origin`
   (exit code 0 means authenticated).
5. When the token expires: generate a new one and overwrite
   `~/.secrets/frc_2026.token`. Nothing else changes.

**Gotcha (cost us one try):** Git for Windows runs `!` helpers through its own
MSYS bash, which rewrites any argument that looks like a Unix path.
`/home/rmackie/...` became `C:/Program Files/Git/home/rmackie/...`, which
gave "No such file or directory". `MSYS_NO_PATHCONV=1` turns that rewriting off.

**Working from Windows directly** (PowerShell, VS Code): the same helper works,
because it's in the repo's `.git/config` and calls `wsl.exe` itself.

## Remote

```bash
git.exe remote add origin https://github.com/RobMackie/frc_2026.git   # done 2026-11-29
git.exe push -u origin main
```
