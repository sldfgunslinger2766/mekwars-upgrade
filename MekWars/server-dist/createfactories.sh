#!/bin/sh
# Puts factories into data/planets.xml, where MegaMek's unit files say that units are made.
# Without arguments a window opens; --help lists the arguments.
cd "$(dirname "$0")" || exit 1
mkdir -p logs
exec sh runtime/java.sh -cp MekWarsServer.jar mekwars.server.tools.FactoryCreatorMain "$@"
