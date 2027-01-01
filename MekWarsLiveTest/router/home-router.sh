#!/bin/bash
# Makes a home network, a router with UPnP and an "internet" on one Linux computer, for the live test. They are network
# namespaces, which cannot reach the real network or each other except through this router. See docs/live-test.md.
# They have no name service either, so the computer cannot look up its own name. MekWars has to work with that, too.
#
#   start            makes the networks and starts the router (miniupnpd, which many home routers use)
#   check            opens and closes a port and tries it from outside
#   home <command>   runs a command in the home network
#   outside <command>  runs a command in the internet
#   rules            prints "PORT <number>" for every open TCP port
#   address          prints the address of the router in the internet
#
# It needs sudo without a password, iproute2, nftables, miniupnpd-nftables and miniupnpc.
set -euo pipefail

HOME_ADDRESS=192.168.77.10
ROUTER_ADDRESS=192.168.77.1
# The namespaces are separate, so this only has to look public: miniupnpd opens nothing behind a reserved address.
PUBLIC_ADDRESS=11.22.33.1
OUTSIDE_ADDRESS=11.22.33.2
DESCRIPTION="http://${ROUTER_ADDRESS}:5000/rootDesc.xml"
CHECK_PORT=2399
FOLDER=/tmp/mekwars-home-router

# Runs a command in a namespace as the same user. sudo removes some variables, among them JAVA_TOOL_OPTIONS.
inside() {
    local network="$1" name
    shift
    local variables=("PATH=$PATH" "HOME=$HOME")
    for name in DISPLAY XAUTHORITY JAVA_HOME JAVA_TOOL_OPTIONS LANG; do
        if [[ -n "${!name:-}" ]]; then
            variables+=("$name=${!name}")
        fi
    done
    sudo ip netns exec "$network" sudo -u "$(id -un)" env "${variables[@]}" "$@"
}

start() {
    mkdir -p "$FOLDER"
    for network in mw-home mw-router mw-internet; do
        sudo ip netns add "$network"
        sudo ip -n "$network" link set lo up
    done
    sudo ip link add home0 netns mw-home type veth peer name lan0 netns mw-router
    sudo ip link add out0 netns mw-internet type veth peer name wan0 netns mw-router
    sudo ip -n mw-home address add "$HOME_ADDRESS/24" dev home0
    sudo ip -n mw-router address add "$ROUTER_ADDRESS/24" dev lan0
    sudo ip -n mw-router address add "$PUBLIC_ADDRESS/24" dev wan0
    sudo ip -n mw-internet address add "$OUTSIDE_ADDRESS/24" dev out0
    sudo ip -n mw-home link set home0 up
    sudo ip -n mw-router link set lan0 up
    sudo ip -n mw-router link set wan0 up
    sudo ip -n mw-internet link set out0 up
    sudo ip -n mw-home route add default via "$ROUTER_ADDRESS"
    sudo ip netns exec mw-router sysctl -q -w net.ipv4.ip_forward=1

    # Like a home router: everybody inside gets out, nobody outside gets in
    sudo ip netns exec mw-router nft -f - <<'RULES'
table inet filter {
    chain miniupnpd {
    }
    chain forward {
        type filter hook forward priority 0; policy drop;
        ct state established,related accept
        iifname "lan0" oifname "wan0" accept
        jump miniupnpd
    }
}
table inet nat {
    chain prerouting_miniupnpd {
    }
    chain postrouting_miniupnpd {
    }
    chain prerouting {
        type nat hook prerouting priority -100; policy accept;
        jump prerouting_miniupnpd
    }
    chain postrouting {
        type nat hook postrouting priority 100; policy accept;
        jump postrouting_miniupnpd
        oifname "wan0" masquerade
    }
}
RULES

    cat > "$FOLDER/miniupnpd.conf" <<SETTINGS
ext_ifname=wan0
listening_ip=lan0
http_port=5000
enable_upnp=yes
ipv6_disable=yes
secure_mode=yes
upnp_table_name=filter
upnp_nat_table_name=nat
upnp_forward_chain=miniupnpd
upnp_nat_chain=prerouting_miniupnpd
upnp_nat_postrouting_chain=postrouting_miniupnpd
uuid=7a0f2b1e-5b0e-4a52-9d0e-2f6c1f3b7a10
allow 1024-65535 ${HOME_ADDRESS}/24 1024-65535
deny 0-65535 0.0.0.0/0 0-65535
SETTINGS
    # -d: stay in the foreground and write to the output
    sudo ip netns exec mw-router miniupnpd -d -f "$FOLDER/miniupnpd.conf" -P "$FOLDER/miniupnpd.pid" \
        > "$FOLDER/miniupnpd.log" 2>&1 &
    disown
    for _ in {1..20}; do
        if inside mw-home curl -s -f -o "$FOLDER/description.xml" --max-time 2 "$DESCRIPTION"; then
            echo "The router answers."
            return
        fi
        sleep 0.5
    done
    echo "The router does not start:"
    cat "$FOLDER/miniupnpd.log"
    return 1
}

rules() {
    local list
    list="$(inside mw-home upnpc -u "$DESCRIPTION" -l)"
    sed -n -E 's/^ *[0-9]+ TCP +([0-9]+)->.*/PORT \1/p' <<< "$list"
}

is_reachable() {
    inside mw-internet curl -s -f -o /dev/null --max-time 3 "http://${PUBLIC_ADDRESS}:${CHECK_PORT}/"
}

expect() {
    local expected="$1" when="$2" actual=closed
    if is_reachable; then
        actual=open
    fi
    echo "$when: the port is $actual"
    if [[ "$actual" != "$expected" ]]; then
        sudo ip netns exec mw-router nft list ruleset
        cat "$FOLDER/miniupnpd.log"
        return 1
    fi
}

check() {
    mkdir -p "$FOLDER/web"
    inside mw-home python3 -m http.server "$CHECK_PORT" --directory "$FOLDER/web" > /dev/null 2>&1 &
    local web=$!
    trap 'sudo kill '"$web"' || true' EXIT
    sleep 1
    inside mw-home curl -s -f -o /dev/null "http://127.0.0.1:${CHECK_PORT}/"
    expect closed "Before"
    inside mw-home upnpc -u "$DESCRIPTION" -a "$HOME_ADDRESS" "$CHECK_PORT" "$CHECK_PORT" TCP
    expect open "After opening it"
    [[ "$(rules)" == "PORT $CHECK_PORT" ]]
    inside mw-home upnpc -u "$DESCRIPTION" -d "$CHECK_PORT" TCP
    expect closed "After closing it"
    [[ -z "$(rules)" ]]
}

command="${1:-}"
shift || true
case "$command" in
    start) start ;;
    check) check ;;
    home) inside mw-home "$@" ;;
    outside) inside mw-internet "$@" ;;
    rules) rules ;;
    address) echo "$PUBLIC_ADDRESS" ;;
    *) sed -n '2,14p' "$0"; exit 2 ;;
esac
