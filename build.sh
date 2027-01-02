#!/bin/bash
# Usage: ANDROID_SDK=/path/to/sdk ./build.sh   (needs platform 35, build-tools 35.0.0, JDK 17+, Gradle 8.14)
set -euo pipefail
cd "$(dirname "$0")"
: "${SWEETSTOP_KEY_PASSWORD:?Choose a password for your signing key and set it in this variable}"
export SWEETSTOP_KEY_PASSWORD
# Made on the first build. Keep it and its password private: updates only install over an app signed with the same key.
[ -f signing.keystore ] || keytool -genkeypair -keystore signing.keystore -storepass:env SWEETSTOP_KEY_PASSWORD \
  -alias sweetstop -keyalg RSA -keysize 2048 -validity 10000 -dname CN=SweetStop
mkdir -p build/test
javac -d build/test app/src/in/sweetstop/{SweetMatcher,Screen,Guard,Codes,Replies,Services,Visit}.java test/in/sweetstop/LogicTest.java
java -cp build/test in.sweetstop.LogicTest
ANDROID_HOME=$ANDROID_SDK gradle --console=plain -q ${ABIS:+-Pabis=$ABIS} :app:assembleRelease
cp app/build/outputs/apk/release/app-release.apk SweetStop.apk
"$ANDROID_SDK"/build-tools/35.0.0/apksigner verify SweetStop.apk && ls -l SweetStop.apk
