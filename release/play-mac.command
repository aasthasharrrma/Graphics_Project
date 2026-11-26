#!/bin/sh
# Double-click to play Lumen Labyrinth on macOS (requires Java 21+).
cd "$(dirname "$0")"
exec java -XstartOnFirstThread -jar LumenLabyrinth.jar
