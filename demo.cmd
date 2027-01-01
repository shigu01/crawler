@echo off
setlocal
cd /d "%~dp0" || exit /b 1
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" (
    "%JAVA_HOME%\bin\java.exe" tools\Run.java
    goto result
)
where.exe javac.exe >nul 2>&1
if errorlevel 1 (
    echo JDK 21 or later is required. See docs\setup.md.
    echo Windows: winget install --id EclipseAdoptium.Temurin.25.JDK -e
    exit /b 1
)
java.exe tools\Run.java
:result
if errorlevel 1 (
    echo Demo failed. Check your JDK version ^(21 or later^) and see docs\setup.md.
    exit /b 1
)
exit /b 0
