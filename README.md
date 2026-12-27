## Fishgram

An unofficial Telegram client for Android, based on the
[official source](https://github.com/DrKLO/Telegram) 13.4.6 (7421), so Stories, Stars and Premium
work as they do there. GPL-2.0, like the original.

### Local donations

Pretend gifts and tips that exist only on your phone:

- **Donate (local)** in the menu of any chat, and a **Local gifts** row in every profile
- A note in the chat for each donation, marked as local (not in groups with topics)
- 8 gifts and 4 tip sizes, or any amount you type, with an optional note and an animation
- **Settings > Fishgram Settings > Local donations**: pretend coins, unlimited mode, top supported list, reset
- Bronze / silver / gold tiers at 100 / 1000 / 5000 coins, kept separately for each account

No real money or Telegram Stars are involved, nothing is sent to Telegram, and the other person never sees it.
The code is in `TMessagesProj/src/main/java/org/telegram/fishgram`. Put real donation links in `FishgramConfig.java`.

### Other settings

**Settings > Fishgram Settings** can also show seconds in message times, hide the Stories bar and hide your own
phone number on screen.

### Build on GitHub

1. Create an app at <https://my.telegram.org> to get an `api_id` and `api_hash`.
2. In the repository, open Settings > Secrets and variables > Actions, and add `APP_ID` and `API_HASH`.
3. Open Actions > Build APK > Run workflow, then download `fishgram-arm64-v8a`.

Builds are signed with the public test key from Telegram's repository. Before you share an APK with
anyone, use your own key: add the secrets `KEYSTORE_B64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

### Build locally

JDK 17, Android SDK 36, NDK 27.2.12479018, CMake 3.22.1. Clone with `--recursive --shallow-submodules`,
put `APP_ID=...` and `API_HASH=...` in `local.properties`, then run
`./gradlew :TMessagesProj_AppStandalone:assembleAfatStandalone -Pabis=arm64-v8a`.

### Known limits

- `google-services.json` is a placeholder, so push notifications need your own Firebase project.
- Passkeys and Telegram's in-app updater are off, because they only work in the official app.
