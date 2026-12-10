set -e
AJ=/home/claude/sdk/android-35.jar
rm -rf build && mkdir -p build/gen build/classes build/flat
aapt2 compile --dir res -o build/flat/
aapt2 link -o build/base.apk -I /usr/lib/android-sdk/platforms/android-23/android.jar --manifest AndroidManifest.xml --java build/gen \
  --min-sdk-version 29 --target-sdk-version 35 --version-code 17 --version-name 0.9.0 build/flat/*.flat
javac -source 8 -target 8 -bootclasspath $AJ -Xlint:-options -nowarn -d build/classes $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes
cp build/base.apk build/unsigned.apk && (cd build && zip -q -j unsigned.apk classes.dex)
zipalign -f -p 4 build/unsigned.apk build/aligned.apk
apksigner sign --ks release.jks --ks-pass pass:blodroid --key-pass pass:blodroid --out build/Blodi-Tools.apk build/aligned.apk
apksigner verify build/Blodi-Tools.apk && echo SIGNED-OK
ls -la build/Blodi-Tools.apk
