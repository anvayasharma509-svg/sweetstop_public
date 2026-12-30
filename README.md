# SweetStop

An Android app that covers the pay button when there's a sweet in a Swiggy, Instamart, Zomato, Blinkit or
Zepto cart. Dark chocolate is allowed. Two trusted contacts get an SMS when it blocks something or is switched off,
and one of them holds one-time codes that allow sweets for 15 minutes.

It has no internet permission. Cart text is read on the phone; Swiggy's food cart gives apps no text, so that page is
read from a picture that is never saved.

- [SETUP.md](SETUP.md): install, practise, lock, and known limits
- `app/`: the app
- `test/`: logic checks that run without a phone
- `fakecart/`: a pretend cart for testing on an emulator. Never install it on a phone that has Blinkit.

## Before you use it

- Install it only on your own phone, and get the agreement of the people it will text.
- It uses Android's accessibility permission, which can read the screen. The code limits it to the delivery apps, and
  you can check that in `app/src/in/sweetstop/GuardService.java`.
- It is a personal project, not a product. It can miss sweets, block other items by mistake, and stop working when a
  delivery app changes.
- It is not affiliated with or endorsed by Swiggy, Zomato, Blinkit, Zepto or any brand named in the word lists.

## Build

Needs JDK 17+, Gradle 8.14, and the Android SDK with platform 35 and build-tools 35.0.0.

```bash
SWEETSTOP_KEY_PASSWORD='choose-your-own' ANDROID_SDK=/path/to/sdk ./build.sh
```

This runs the logic checks and writes `SweetStop.apk` for 64-bit ARM phones. For an x86 emulator, add `ABIS=x86_64`.

The first build makes your own `signing.keystore`. Back it up privately with its password, because updates only install
over an app signed with the same key. Git ignores it, so it won't be committed by accident.

## Reporting a problem

"Show what SweetStop last read" can include your address, phone number and order. Remove them before posting an issue.
