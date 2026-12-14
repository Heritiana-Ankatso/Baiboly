#!/usr/bin/env bash
# Puts the Robolectric jars listed in gradle/robolectric-jars.txt into the directory given as $1,
# skipping those already there (CI keeps the directory between runs), and checks each against its SHA-256.
# Maven Central (repo1.maven.org) often answers 429 (too many requests) for these large jars, which made
# Robolectric's own download fail during the tests. So they come first from Google's mirror of Maven Central,
# then from Maven Central itself, with retries; the pinned SHA-256 makes either source safe.
set -euo pipefail
dir="${1:?usage: fetch_robolectric_jars.sh DIR}"
mkdir -p "$dir"
grep -v '^#' "$(dirname "$0")/../gradle/robolectric-jars.txt" | while read -r version sha; do
    [ -n "$version" ] || continue
    jar="$dir/android-all-instrumented-$version.jar"
    if ! echo "$sha  $jar" | sha256sum --check --status 2>/dev/null; then
        echo "Fetching android-all-instrumented $version"
        path="org/robolectric/android-all-instrumented/$version/android-all-instrumented-$version.jar"
        ok=""
        for base in https://maven-central.storage-download.googleapis.com/maven2 https://repo1.maven.org/maven2; do
            if curl -fsSL --retry 4 --retry-all-errors --retry-delay 15 -o "$jar.part" "$base/$path" \
                && echo "$sha  $jar.part" | sha256sum --check --status; then
                ok=1; break
            fi
            echo "  not from $base"
        done
        [ -n "$ok" ] || { echo "Could not fetch android-all-instrumented $version"; rm -f "$jar.part"; exit 1; }
        mv "$jar.part" "$jar"
    fi
done
