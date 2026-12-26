#!/bin/sh
# Starts the MekWars client.
# -UseBASE64Intrinsics avoids a security problem in older releases of Java 21; see MegaMek's build.gradle.
cd "$(dirname "$0")" || exit 1
mkdir -p logs
exec sh runtime/java.sh -Xmx4096m -XX:-UseBASE64Intrinsics -Dsun.awt.disablegrab=true -jar MekWarsClient.jar
