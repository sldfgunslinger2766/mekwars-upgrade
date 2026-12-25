#!/bin/sh
# Starts the MekWars campaign server. The settings are in data/serverconfig.txt. Needs Java 21.
# Before the first start a wizard opens that sets up the server. The option --no-wizard skips it.
# -UseBASE64Intrinsics avoids a security problem in older releases of Java 21; see MegaMek's build.gradle.
cd "$(dirname "$0")" || exit 1
mkdir -p logs
exec java -Xmx2048m -XX:-UseBASE64Intrinsics -jar MekWarsServer.jar "$@"
