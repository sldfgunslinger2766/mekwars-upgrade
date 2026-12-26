@echo off
rem Starts a dedicated host. Set the name, server and owners in data\mwconfig.txt first.
rem -UseBASE64Intrinsics avoids a security problem in older releases of Java 21; see MegaMek's build.gradle.
cd /d "%~dp0"
if not exist logs mkdir logs
call runtime\java.bat -Xmx1024m -XX:-UseBASE64Intrinsics -Djava.awt.headless=true -jar MekWarsDed.jar
if errorlevel 1 (
    echo The dedicated host stopped with an error. Check data\mwconfig.txt and the files in the logs folder.
    pause
)
