#!/bin/sh
# Starts the MekWars client. Needs Java 21.
# -UseBASE64Intrinsics avoids a security problem in older releases of Java 21; see MegaMek's build.gradle.
cd "$(dirname "$0")" || exit 1
mkdir -p logs
exec java -Xmx4096m -XX:-UseBASE64Intrinsics -Dsun.awt.disablegrab=true -jar MekWarsClient.jar
