@echo off
setlocal
set "JAVA_EXE="
if exist "C:\Program Files (x86)\Java\jdk1.8.0_202\bin\java.exe" set "JAVA_EXE=C:\Program Files (x86)\Java\jdk1.8.0_202\bin\java.exe"
if "%JAVA_EXE%"=="" if exist "C:\Program Files\Java\jdk-17\bin\java.exe" set "JAVA_EXE=C:\Program Files\Java\jdk-17\bin\java.exe"
if "%JAVA_EXE%"=="" set "JAVA_EXE=java"

if exist "target\smart-hms-1.0.0.jar" (
    echo Launching SmartHMS using %JAVA_EXE%...
    "%JAVA_EXE%" -jar "target\smart-hms-1.0.0.jar"
) else (
    echo JAR not found. Please build the project first with Maven.
    pause
)
endlocal
