@echo off
rem Starts the MekWars campaign server. The settings are in data\serverconfig.txt.
rem Before the first start a wizard opens that sets up the server. The option --no-wizard skips it.
rem -UseBASE64Intrinsics avoids a security problem in older releases of Java 21; see MegaMek's build.gradle.
cd /d "%~dp0"
if not exist logs mkdir logs
call runtime\java.bat -Xmx2048m -XX:-UseBASE64Intrinsics -jar MekWarsServer.jar %*
if errorlevel 1 (
    echo The server stopped with an error. Check the files in the logs folder.
    pause
)
