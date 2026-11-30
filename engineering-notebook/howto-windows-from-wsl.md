# How to run Windows commands from WSL (and the quoting traps)

## Basics

- Windows drive from WSL: `/mnt/c/...`. Convert paths with `wslpath -w /mnt/c/...` → `C:\...`
  and `wslpath -u 'C:\...'` → `/mnt/c/...`.
- Run Windows programs directly: `powershell.exe`, `cmd.exe /c "..."`, `git.exe`.
- Start from `cd /mnt/c` so Windows programs don't complain about a `\\wsl$` working directory.
- Windows output has CRLF line endings; pipe through `tr -d '\r'` before grepping.

## The `$_` trap (bit us on 2026-11-27)

Inside **double quotes**, bash expands `$_`, `$env:...`, `$(...)` *before*
PowerShell sees them. `$_` became the word `unsetenv`, and every
`Remove-Item` pointed at a nonexistent path.

```bash
# BROKEN: bash replaces $_ before PowerShell runs
powershell.exe -NoProfile -Command "'a','b' | % { Remove-Item $_ }"

# CORRECT: \$_ reaches PowerShell as $_
powershell.exe -NoProfile -Command "'a','b' | % { Remove-Item \$_ }"
```

Rule: in a double-quoted `powershell.exe -Command "..."`, escape every
PowerShell `$` as `\$`. If you paste the same command into a real PowerShell
window, use plain `$`.

## Admin-only locations

`C:\Users\Public\Desktop` and `C:\ProgramData\Microsoft\Windows\Start Menu`
are all-users folders, so deleting from them needs an elevated (Admin)
PowerShell or Explorer's admin prompt. A normal WSL shell gets "Access denied".

## Useful one-liners

```bash
# Installed programs matching a pattern
cd /mnt/c && powershell.exe -NoProfile -Command "Get-ItemProperty HKLM:\Software\Microsoft\Windows\CurrentVersion\Uninstall\*,HKLM:\Software\WOW6432Node\Microsoft\Windows\CurrentVersion\Uninstall\* | ? { \$_.DisplayName -match 'FRC|WPILib|NI ' } | Select DisplayName,DisplayVersion | ft -auto"

# What process is holding a folder open (look for java.exe = Gradle daemon, Code.exe = VS Code)
cd /mnt/c && powershell.exe -NoProfile -Command "Get-CimInstance Win32_Process | ? { \$_.CommandLine -match 'frc_2026' } | Select ProcessId,Name"
```
