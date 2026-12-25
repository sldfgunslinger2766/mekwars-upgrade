#!/bin/sh
# Converts the build tables to the syntax of MegaMek's random assignment tables. Needs Java 21.
# The old files are kept in data/buildtables-old. --check only shows what would be done; --help lists the arguments.
cd "$(dirname "$0")" || exit 1
mkdir -p logs
exec java -cp MekWarsServer.jar mekwars.server.tools.BuildTableConverterMain "$@"
