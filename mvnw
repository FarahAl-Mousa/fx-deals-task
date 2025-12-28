#!/bin/sh
# Maven Wrapper - downloads and runs Maven

MAVEN_HOME="$HOME/.m2/wrapper/dists/apache-maven-3.9.6"
MAVEN_BIN="$MAVEN_HOME/bin/mvn"

if [ ! -f "$MAVEN_BIN" ]; then
    echo "Downloading Maven 3.9.6..."
    mkdir -p "$HOME/.m2/wrapper/dists"
    curl -sL "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.6/apache-maven-3.9.6-bin.tar.gz" | tar -xz -C "$HOME/.m2/wrapper/dists"
fi

exec "$MAVEN_BIN" "$@"
