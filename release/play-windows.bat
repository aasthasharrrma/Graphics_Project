@echo off
rem Double-click to play Lumen Labyrinth on Windows (requires Java 21+).
cd /d "%~dp0"
java -jar LumenLabyrinth.jar
if errorlevel 1 pause
