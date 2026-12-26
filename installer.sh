#!/usr/bin/env bash
# Installs Spillersporing in the Minecraft launcher on Mac and Linux: Fabric, Fabric API and the mod.
# Usage: ./installer.sh, or with another Minecraft folder: ./installer.sh "/path/to/.minecraft"
set -euo pipefail

mc=26.4.1
loader=0.20.1
versjon="fabric-loader-$loader-$mc"
api="fabric-api-0.170.1+26.4.1.jar"
api_url="https://cdn.modrinth.com/data/P7dR8mSH/versions/PBs6hru1/fabric-api-0.170.1%2B26.4.1.jar"
api_sha512="376b56e67cd1fba6d07580b5fe905e7a8ae9b624aa19ea5014cee05e077c72153f50a03b6c23dc8f3f28069c86418260149201a787eb21a7aed4c07852d0f5f4"

stopp() { echo "ERROR: $1" >&2; exit 1; }
her="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

if [ $# -gt 0 ]; then mappe="$1"
elif [ "$(uname)" = Darwin ]; then mappe="$HOME/Library/Application Support/minecraft"
else mappe="$HOME/.minecraft"
fi

jar=("$her"/ferdig/spillersporing-*.jar)
[ ${#jar[@]} -eq 1 ] && [ -f "${jar[0]}" ] || stopp "Could not find the mod file in $her/ferdig. Download the whole repo."
profiler="$mappe/launcher_profiles.json"
[ -f "$profiler" ] || stopp "Could not find Minecraft Java Edition in $mappe. Open the Minecraft launcher once, close it, and try again."
if pgrep -f 'minecraft-launcher|Minecraft\.app' >/dev/null 2>&1; then stopp "Close the Minecraft launcher, and try again."; fi

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

echo "Downloading Fabric $loader ..."
curl -fsSL "https://meta.fabricmc.net/v2/versions/loader/$mc/$loader/profile/json" -o "$tmp/versjon.json"
grep -q "\"id\" *: *\"$versjon\"" "$tmp/versjon.json" || stopp "Unexpected answer from Fabric."
echo "Downloading Fabric API ..."
curl -fsSL "$api_url" -o "$tmp/api.jar"
if command -v sha512sum >/dev/null; then sum="$(sha512sum < "$tmp/api.jar")"; else sum="$(shasum -a 512 < "$tmp/api.jar")"; fi
[ "${sum%% *}" = "$api_sha512" ] || stopp "Fabric API has the wrong checksum. Nothing is installed."

mkdir -p "$mappe/versions/$versjon" "$mappe/mods"
cp "$tmp/versjon.json" "$mappe/versions/$versjon/$versjon.json"
rm -f "$mappe"/mods/spillersporing-*.jar
cp "$tmp/api.jar" "$mappe/mods/$api"
cp "${jar[0]}" "$mappe/mods/"

if ! grep -q '"spillersporing"[[:space:]]*:' "$profiler"; then
	tid="$(date -u +%Y-%m-%dT%H:%M:%S.000Z)"
	ny="\"spillersporing\" : { \"created\" : \"$tid\", \"icon\" : \"Grass\", \"lastUsed\" : \"$tid\", \"lastVersionId\" : \"$versjon\", \"name\" : \"Spillersporing\", \"type\" : \"custom\" }"
	if ny="$ny" awk '
		{ alt = alt $0 "\n" }
		END {
			if (!match(alt, /"profiles"[ \t\r\n]*:[ \t\r\n]*[{]/)) exit 1
			rest = substr(alt, RSTART + RLENGTH)
			komma = rest ~ /^[ \t\r\n]*[}]/ ? "" : ","
			printf "%s\n    %s%s%s", substr(alt, 1, RSTART + RLENGTH - 1), ENVIRON["ny"], komma, rest
		}' "$profiler" > "$tmp/profiler.json"; then
		cp "$profiler" "$profiler.spillersporing-kopi"
		cat "$tmp/profiler.json" > "$profiler"
	else
		echo "Could not add a profile. Choose the version $versjon yourself in the launcher."
	fi
fi

andre="$(cd "$mappe/mods" && ls | grep '\.jar$' | grep -v -e '^spillersporing-' -e "^$api\$" || true)"
if [ -n "$andre" ]; then
	printf 'Note: You also have other mods. They must support Minecraft %s, or the game will not start:\n%s\n' "$mc" "$andre"
fi
printf '\nDONE. Open the Minecraft launcher, choose "Spillersporing" and press Play.\n'
