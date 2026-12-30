# My-apk 1.0 validation

Delivered APK SHA-256: `3a1f3011138b16b17a163fc1f928747ebbeb82cd37cea8734b693ef7a412397d`.

Signing certificate SHA-256: `83373a202d3159512de0239bc2b116ff2753679235d62e8a02c580cb97114290`. Signature v2 and v3 verified; archive integrity checked. APK declares no Android permissions, has no external SDKs or native modules, and is not debuggable by default. Minimum Android 7 (API 24), target 35.

## Executed checks

- 16 JVM link-validation tests: pass.
- Android 7 x86_64 emulator: APK installed and MainActivity started successfully; screenshot checked.
- Saved synthetic Instagram post URL via Android SEND intent. Tracking query removed; collection displayed, survived process restart, and record deletion worked.
- Rejected a lookalike Instagram hostname.
- With no ephemeral-compatible browser, private launch refused to downgrade. A separate test-only mock browser advertising the correct service feature received the expected ephemeral and session extras. No actual Instagram login or live private-browser session was attempted.
- Final signed build reinstalled and launched. Instrumentation invoked the actual copyMedia method with a synthetic PNG and test Android content providers. Output was byte-identical to the 68-byte input; no AndroidRuntime exception was logged.

## Not established

The legacy emulator's DocumentsUI did not complete a save during simulated taps; the transfer logic was verified separately via instrumentation. End-to-end selection on a current physical phone, system screen-lock confirmation and real Chrome ephemeral history/cookie deletion were not tested. Instagram login, real feed behavior, ad filtering and downloading from arbitrary posts are not guaranteed by these tests. No account credentials or private user media were used.

The signing key and recovery secret are deliberately absent from this public branch.
