# JARVIS Android Starter

यह Android Studio के लिए पूरा शुरुआती Kotlin + Jetpack Compose प्रोजेक्ट है।

## क्या शामिल है
- Futuristic dark UI
- Gemini text chat (Hindi / English / Hinglish)
- Android Speech-to-Text launcher button (device speech service पर निर्भर)
- Android Text-to-Speech replies
- Settings में API key दर्ज करने का विकल्प
- सीमित conversation context

## जरूरी सुरक्षा सूचना
यह starter API key को app की private SharedPreferences में रखता है, लेकिन यह production-grade encrypted vault नहीं है। APK reverse-engineering से client-side key पूरी तरह सुरक्षित नहीं रहती। इसे केवल निजी prototype के रूप में इस्तेमाल करें; सार्वजनिक रूप से APK वितरित करने से पहले backend proxy, rate limits और proper secret management जोड़ें। API key को source code या APK में hard-code न करें।

## Build करने के लिए
1. Android Studio (latest stable) वाले कंप्यूटर पर ZIP extract करें।
2. Android Studio > Open > इस folder को चुनें।
3. Gradle Sync पूरा होने दें (JDK 17 आवश्यक)।
4. फोन में Developer Options और USB Debugging चालू करके Run करें, या Build > Build APK(s) चुनें।
5. App खोलकर Settings में अपनी Gemini API key खुद दर्ज करें।

## Model
इस starter में `gemini-3.5-flash` REST endpoint रखा गया है। यदि आपके AI Studio project में यह model उपलब्ध न हो, तो Google AI Studio में उपलब्ध stable model name के अनुसार `MainActivity.kt` में model id बदलें।

## सीमाएं
- यह पहला prototype है, production release नहीं।
- Voice input Android के speech recognizer से आता है; हमेशा सुनने वाला wake-word mode शामिल नहीं है।
- Chat history app बंद होने पर persist नहीं होती।
- Android APK इस source archive में शामिल नहीं है; APK Android Studio से build करना होगा।
