# TPGtahC Ultimate

Android Kotlin starter project for the TPGtahC AI assistant.

## Included
- OpenAI Responses API chat (API key is held in memory for the current app process)
- Conversation context while the app is open
- Google search opened in the browser
- Explicitly user-enabled Android Accessibility service with manual Back, swipe-up, and coordinate-tap buttons
- GitHub Actions workflow to build a debug APK

## Build APK on GitHub
1. Open the repository's Actions tab.
2. Select **Build TPGtahC APK**.
3. Choose **Run workflow** (or push a commit to main).
4. Open the completed run and download the **TPGtahC-debug-apk** artifact.
5. Extract the artifact ZIP and install app-debug.apk on your Android device.

## Important limitations
- This project is source code; GitHub Actions must build the APK.
- Google search opens the browser; it does not automatically crawl pages or provide citations inside the chat.
- Screen capture and sending screen images to the model are not implemented.
- Accessibility actions are manually triggered in the app after the user enables the Android service. Accessibility access is powerful; enable it only if you understand and accept the permission.
- API access is billed separately from ChatGPT subscriptions. Do not share your API key or distribute an APK containing a personal key. A production app should use a secure backend.
