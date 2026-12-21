#!/bin/bash
# Build lokal di VM Muse: JDK/SDK/Gradle dari ~/workspace/android-tools,
# dependensi yang gagal TLS diambil ke local-maven oleh fetch-deps.py.
set -u
cd "$(dirname "$0")/.."
export JAVA_HOME=$HOME/workspace/android-tools/jdk-17.0.21.1+2
export ANDROID_HOME=$HOME/workspace/android-tools/sdk
export PATH=$JAVA_HOME/bin:$PATH
export GRADLE_USER_HOME=$HOME/workspace/.gradle
export JAVA_TOOL_OPTIONS="-Djava.net.preferIPv4Stack=true"
export GRADLE_OPTS="-XX:MaxMetaspaceSize=448m -Xms64m -Xmx640m -XX:+UseSerialGC"
GRADLE_BIN=$(ls $HOME/workspace/.gradle/wrapper/dists/gradle-8.12-all/*/gradle-8.12/bin/gradle | head -1)
for i in $(seq 1 15); do
  echo "=== iter $i"
  $GRADLE_BIN :app:assembleDebug :app:testDebugUnitTest > /tmp/tk-build.log 2>&1
  ec=$?
  grep -E "BUILD|error:" /tmp/tk-build.log | tail -3
  if [ $ec -eq 0 ]; then echo BUILD_OK; exit 0; fi
  python3 scripts/fetch-deps.py /tmp/tk-build.log | tail -3
done
grep -E "^e: " /tmp/tk-build.log | head -30
exit 1
