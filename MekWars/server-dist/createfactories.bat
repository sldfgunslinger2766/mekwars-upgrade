@echo off
rem Puts factories into data\planets.xml, where MegaMek's unit files say that units are made.
rem Without arguments a window opens; --help lists the arguments.
cd /d "%~dp0"
if not exist logs mkdir logs
call runtime\java.bat -cp MekWarsServer.jar mekwars.server.tools.FactoryCreatorMain %*
if errorlevel 1 if "%~1"=="" pause
