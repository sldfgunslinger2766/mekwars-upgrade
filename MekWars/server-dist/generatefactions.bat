@echo off
rem Creates data\factions.xml, and on request the map, for a new campaign from MegaMek's data. Needs Java 21.
rem Without arguments a window opens; --help lists the arguments.
cd /d "%~dp0"
if not exist logs mkdir logs
java -cp MekWarsServer.jar mekwars.server.tools.FactionGeneratorMain %*
if errorlevel 1 if "%~1"=="" pause
