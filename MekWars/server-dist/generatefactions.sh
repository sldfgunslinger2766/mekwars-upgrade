#!/bin/sh
# Creates data/factions.xml, and on request the map, for a new campaign from MegaMek's data. Needs Java 21.
# Without arguments a window opens; --help lists the arguments.
cd "$(dirname "$0")" || exit 1
mkdir -p logs
exec java -cp MekWarsServer.jar mekwars.server.tools.FactionGeneratorMain "$@"
