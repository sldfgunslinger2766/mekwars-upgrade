@echo off
rem Starts the MekWars client.
rem -UseBASE64Intrinsics avoids a security problem in older releases of Java 21; see MegaMek's build.gradle.
cd /d "%~dp0"
if not exist logs mkdir logs
rem Compares this client with its server first. The updater runs from a copy, so that it can replace itself.
if exist MekWarsAutoUpdate.jar (
    if not exist update-tmp mkdir update-tmp
    copy /y MekWarsAutoUpdate.jar update-tmp\updater.jar >nul
    call runtime\java.bat -jar update-tmp\updater.jar CHECK
)
call runtime\java.bat -Xmx4096m -XX:-UseBASE64Intrinsics -Dsun.awt.disablegrab=true -jar MekWarsClient.jar
if errorlevel 1 (
    echo The client could not start. Check the files in the logs folder.
    pause
)
