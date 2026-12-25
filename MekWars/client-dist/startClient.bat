@echo off
rem Starts the MekWars client. Needs Java 21.
rem -UseBASE64Intrinsics avoids a security problem in older releases of Java 21; see MegaMek's build.gradle.
cd /d "%~dp0"
if not exist logs mkdir logs
java -Xmx4096m -XX:-UseBASE64Intrinsics -Dsun.awt.disablegrab=true -jar MekWarsClient.jar
if errorlevel 1 (
    echo The client could not start. Check that Java 21 is installed and that "java -version" shows it.
    pause
)
