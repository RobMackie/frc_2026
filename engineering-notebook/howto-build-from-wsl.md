# How to build a robot project from WSL (or a plain terminal)

The robot projects live on the Windows drive and build with **Windows** Gradle
and the **WPILib 2026 JDK**, which is what 2026 WPILib VS Code does.

## From 2026 WPILib VS Code (the normal way)

Open the project folder (e.g. `kitbot\2026KitBotClasses`) in **2026 WPILib VS Code**,
not a system-installed VS Code. Then press Ctrl+Shift+P and run
**WPILib: Build Robot Code**, or **WPILib: Deploy Robot Code** while connected to the robot.

## From WSL

```bash
cd /mnt/c && cmd.exe /c "set JAVA_HOME=C:\Users\Public\wpilib\2026\jdk&& cd /d C:\Users\rob.mackie\Documents\frc_2026\kitbot\2026KitBotClasses && gradlew.bat build --console=plain"
```

Notes:
- `set JAVA_HOME=...&&` with **no space before `&&`**, or the space becomes part of the path.
- `cd /mnt/c` first so `cmd.exe` doesn't warn about a UNC (`\\wsl$`) working directory.
- Pipe through `tr -d '\r'` if you want to grep the output.
- Deploy: replace `build` with `deploy`. This needs the robot reachable at
  `10.TE.AM.2`, or over USB at `172.22.11.2`.

## From Windows PowerShell

```powershell
cd C:\Users\rob.mackie\Documents\frc_2026\kitbot\2026KitBotClasses
$env:JAVA_HOME = 'C:\Users\Public\wpilib\2026\jdk'
.\gradlew.bat build
```

## Stop the Gradle daemon when done

Gradle leaves a background `java.exe` running for faster rebuilds. It holds the
project folder open, so Windows will refuse to rename or move the folder until
it's stopped:

```bash
cd /mnt/c && cmd.exe /c "set JAVA_HOME=C:\Users\Public\wpilib\2026\jdk&& cd /d C:\Users\rob.mackie\Documents\frc_2026\kitbot\2026KitBotClasses && gradlew.bat --stop"
```

## Expected result (as of 2026-11-29)

`BUILD SUCCESSFUL`, with 18 `[removal]` warnings about `SparkMax.configure(...)`.
That's a known REVLib deprecation, not an error.
