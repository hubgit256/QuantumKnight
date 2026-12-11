#!/bin/bash
cd "$(dirname "$0")"
exec java -cp out engine.Main
