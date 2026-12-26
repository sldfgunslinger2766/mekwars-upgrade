@echo off
rem Makes the build tables with MegaMek's force generator.
rem Without arguments a window opens; --help lists the arguments.
cd /d "%~dp0"
if not exist logs mkdir logs
call runtime\java.bat -cp MekWarsServer.jar mekwars.server.tools.BuildTableGeneratorMain %*
if errorlevel 1 if "%~1"=="" pause
