# How to add a vendor library (vendordep)

A vendordep is a JSON file in the project's `vendordeps/` folder. It tells
GradleRIO which Maven artifacts to download, e.g. REVLib for SPARK MAX/FLEX, or
Phoenix 6 for CTRE devices. If the code imports `com.revrobotics...` but there's
no `REVLib.json`, the build fails with "package does not exist".

## In 2026 WPILib VS Code (normal way)

Press Ctrl+Shift+P, run **WPILib: Manage Vendor Libraries**, choose
**Install new libraries (online)**, and pick the library. Or paste its JSON URL.

## By hand (what we did on 2026-11-29)

1. Download the vendor's JSON. For REVLib 2026:
   `https://software-metadata.revrobotics.com/REVLib-2026.json`
2. Check it: `name`, `version`, `frcYear` = 2026, and `mavenUrls` points at the
   vendor's own server (`https://maven.revrobotics.com/`).
3. Copy it into `<project>/vendordeps/REVLib.json`.
4. Build. The first build downloads the library.

## Where to find vendordep URLs

The WPILib docs page "3rd Party Libraries" lists the common ones:
https://docs.wpilib.org/en/stable/docs/software/vscode-overview/3rd-party-libraries.html

## Gotcha

Vendordeps are per-year. A 2026 project needs the vendor's **2026** JSON. When
moving to 2027, every vendordep must be replaced with its 2027 version.
