# Fit Forge Studio TV verification

## 11 December 2026

The debug APK installed on the Television_4K Android TV emulator. Its SHA-256 digest was `85C08B495775E9B37E5FBD0CEC626E631EABD29911AEB81B6D8801D28EC065C1`.

| Check | Observed result |
| --- | --- |
| Build variants | Debug and unsigned release APKs built successfully, including release lint checks. |
| Unattended playback | Home switched to Live Gym after inactivity. The local slide changed automatically while the emulator received no remote input. |
| Cold start | Android reported success and the dashboard contained the featured workout. |
| Remote navigation | Selected Live Gym from the navigation rail using directional input and Select. Confirmed the Dashboard control on the playback screen. |
| Back | Returned from Live Gym to Home and verified the featured workout appeared. |
| Exercise library | Opened the movement library using the remote. |
| Muscle Explorer | Opened the anterior muscle view. |
| Timers | Opened the training clock dashboard. |
| Settings | Opening Settings displayed the PIN enrollment or authentication gate. |
| Kotlin unit tests | Seven passed. Four covered timer boundaries, one covered overnight scheduling and two covered trainer overlay rotation. |
| Local content | Validated all exercise references across 25 program entries. The catalog contains 16 exercises and 13 educational articles. |

The navigation script is in `tools/tv-smoke.ps1`. It reads the accessibility hierarchy to confirm the destination reached after each remote action. The timing tests exercise the clock calculation directly.

Physical television testing, visual readability at gym viewing distance, a 12–18-hour playback run, licensed video outage recovery, QR scan testing and complete administrative persistence coverage remain outstanding.


## Exercise tutorials

Run :app:testDebugUnitTest for catalog and link validation. In a non-commercial debug build open Exercises and select Incline push-up. Verify the looping demo, pause, replay, next step, previous step and start again. Check the same controls in a guided workout. With the network disconnected verify written steps remain usable and reconnect to retry the GIF. Box squat should show steps without a network request. With a public authorized Instagram entry configured, verify the TV embed, QR destination and Back behavior.
