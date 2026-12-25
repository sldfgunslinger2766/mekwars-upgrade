#!/bin/sh
# Puts factories into data/planets.xml, where MegaMek's unit files say that units are made. Needs Java 21.
# Without arguments a window opens; --help lists the arguments.
cd "$(dirname "$0")" || exit 1
mkdir -p logs
exec java -cp MekWarsServer.jar mekwars.server.tools.FactoryCreatorMain "$@"
