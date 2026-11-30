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
   nano ~/.secrets/frc_2026.token      # paste the token, save
   chmod 600 ~/.secrets/frc_2026.token
   ```
3. Repo-local credential helper. It only applies to this repo; the token is
   read at push time and never stored in Git's config:
   ```bash
   git.exe config credential.helper ""     # clear inherited helpers for this repo
   git.exe config --add credential.helper "!f() { test \"\$1\" = get && echo username=x-access-token && echo password=\$(wsl.exe cat /home/rmackie/.secrets/frc_2026.token | tr -d '\\r'); }; f"
   ```
   *(To be verified at first push; this section will be updated with what actually worked.)*
4. When the token expires: generate a new one and overwrite the file. Nothing else changes.

## Remote

```bash
git.exe remote add origin https://github.com/<user>/frc_2026.git
git.exe push -u origin main
```
