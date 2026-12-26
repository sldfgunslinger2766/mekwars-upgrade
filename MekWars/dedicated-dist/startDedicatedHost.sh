#!/bin/sh
# Starts a dedicated host. Set the name, server and owners in data/mwconfig.txt first.
# -UseBASE64Intrinsics avoids a security problem in older releases of Java 21; see MegaMek's build.gradle.
cd "$(dirname "$0")" || exit 1
mkdir -p logs
exec sh runtime/java.sh -Xmx1024m -XX:-UseBASE64Intrinsics -Djava.awt.headless=true -jar MekWarsDed.jar
