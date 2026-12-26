#!/bin/sh
# Makes the build tables with MegaMek's force generator.
# Without arguments a window opens; --help lists the arguments.
cd "$(dirname "$0")" || exit 1
mkdir -p logs
exec sh runtime/java.sh -cp MekWarsServer.jar mekwars.server.tools.BuildTableGeneratorMain "$@"
