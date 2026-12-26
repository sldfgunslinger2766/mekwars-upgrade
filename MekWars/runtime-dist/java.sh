#!/bin/sh
# Runs the Java that comes with MekWars, or the installed one if there is none for this system. The other scripts call
# this.
runtime=$(dirname "$0")
home=
case "$(uname -s)-$(uname -m)" in
    Linux-x86_64)
        # systems without this file, such as Alpine, cannot run it
        if [ -e /lib64/ld-linux-x86-64.so.2 ]; then
            home="$runtime/linux-x64"
        fi
        ;;
    Darwin-x86_64)
        home="$runtime/macos-x64/Contents/Home"
        ;;
    Darwin-arm64)
        home="$runtime/macos-aarch64/Contents/Home"
        ;;
esac

if [ -n "$home" ] && [ -f "$home/bin/java" ]; then
    # copying from Windows loses the permissions
    if [ ! -x "$home/bin/java" ]; then
        chmod +x "$home"/bin/* "$home/lib/jspawnhelper"
    fi
    exec "$home/bin/java" "$@"
fi
if command -v java >/dev/null 2>&1; then
    exec java "$@"
fi
echo "MekWars has no Java for this system. Install Java 21." >&2
exit 1
