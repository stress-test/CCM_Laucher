#!/usr/bin/env bash
set -eu
mkdir -p build/probe app/src/debug/assets
javac --release 8 -d build/probe qa/Probe.java
jar cf app/src/debug/assets/probe.jar -C build/probe Probe.class
