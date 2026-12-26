#!/bin/sh
# Starts the MekWars client.
# -UseBASE64Intrinsics avoids a security problem in older releases of Java 21; see MegaMek's build.gradle.
cd "$(dirname "$0")" || exit 1
mkdir -p logs
# Compares this client with its server first. The updater runs from a copy, so that it can replace itself.
if [ -f MekWarsAutoUpdate.jar ]; then
    mkdir -p update-tmp
    cp MekWarsAutoUpdate.jar update-tmp/updater.jar
    sh runtime/java.sh -jar update-tmp/updater.jar CHECK
fi
exec sh runtime/java.sh -Xmx4096m -XX:-UseBASE64Intrinsics -Dsun.awt.disablegrab=true -jar MekWarsClient.jar
