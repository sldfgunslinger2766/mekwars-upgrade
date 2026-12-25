@echo off
rem Converts the build tables to the syntax of MegaMek's random assignment tables. Needs Java 21.
rem The old files are kept in data\buildtables-old. --check only shows what would be done; --help lists the arguments.
cd /d "%~dp0"
if not exist logs mkdir logs
java -cp MekWarsServer.jar mekwars.server.tools.BuildTableConverterMain %*
if "%~1"=="" pause
