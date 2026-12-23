# ULTRON Setup Guide (শুধু phone দিয়ে)

Phone-এর **Chrome browser** ব্যবহার করুন, GitHub app না। কোনো button না পেলে Chrome menu থেকে **Desktop site** চালু করুন।

**নতুন শব্দ**
- Repository: GitHub-এ আপনার project রাখার folder।
- Commit: পরিবর্তন save করা।
- Workflow / Action: GitHub নিজে যে কাজগুলো চালায়।
- Secret: GitHub-এ লুকিয়ে রাখা গোপন মান।
- Artifact: Workflow-এর বানানো download করার file।

## 1. Account ও repository
1. github.com-এ account খুলুন, 2-factor authentication চালু করুন।
2. **+** → **New repository** → নাম `ultron` → **Private** → **Add a README file** টিক → **Create**।

## 2. Workflow file বসানো (একবারই)
1. Repository-তে **Add file** → **Create new file**।
2. নামের ঘরে হুবহু লিখুন: `.github/workflows/build.yml`
3. আলাদা দেওয়া `build.yml`-এর পুরো লেখা paste করুন।
4. **Commit changes**।

## 3. Signing key (একবারই)
APK sign করার key একই থাকলে app update করা যায়।
1. **Settings** → **Secrets and variables** → **Actions** → **New repository secret**।
   - Name: `KEYSTORE_PASSWORD`
   - Value: নিজের বানানো 8+ অক্ষরের password। লিখে রাখুন, chat-এ দেবেন না।
2. **Actions** → **ULTRON** → **Run workflow** → **Create a new signing key** টিক → **Run workflow**।
3. শেষ হলে run খুলে নিচের `signing-key-...` artifact download করুন, unzip করুন।
4. `keystore-base64.txt`-এর পুরো লেখা copy করে নতুন secret বানান: Name `KEYSTORE_BASE64`।
5. File আর password-এর private backup রাখুন (যেমন নিজের Google Drive)। হারালে update দেওয়া যাবে না।
6. GitHub থেকে ওই run টা delete করুন (run page → ... → Delete workflow run)।

## 4. Project upload
1. **Add file** → **Upload files** → `ULTRON.zip` বাছুন (unzip না করে) → **Commit changes**।
2. **Actions** tab-এ workflow চলবে: unzip → push → test → APK। প্রথমবার কয়েক মিনিট লাগতে পারে।
3. সবুজ টিক হলে run খুলে `ULTRON-apk` download করুন।

## 5. Phone-এ install
1. Download করা file unzip করে `ultron.apk` খুলুন।
2. Android চাইলে Chrome বা Files-কে **Install unknown apps** অনুমতি দিন, install-এর পর বন্ধ করে দিন।

## 6. API key
1. aistudio.google.com/app/apikey থেকে key বানান।
2. ULTRON app → Settings → paste → **Save**। Key GitHub-এ বা chat-এ দেবেন না।

App প্রথমবার দরকার হলে Microphone, Contacts বা Notification অনুমতি চাইবে। না দিলে শুধু ওই feature কাজ করবে না।

## 7. Test list
1. "Hello" লিখুন
2. Mic চেপে কথা বলুন
3. "flashlight on koro"
4. "2 minute por amake mone koriye dio"
5. "mone rekho amar priyo rong neel", পরে "amar priyo rong ki?"

## Update
নতুন `ULTRON.zip` upload করুন, তারপর নতুন APK পুরনোটার উপরেই install করুন।
ZIP upload করলে `build.yml` বদলায় না। সেটা বদলাতে হলে GitHub-এ file টা edit করতে হবে।

## Release
**Releases** → **Draft a new release** → tag `v0.1.0` → **Publish**। APK release-এ যুক্ত হবে।

## Rollback
পুরনো ZIP আবার upload করুন। নতুন build-এর version number বেশি হয়, তাই উপরেই install হবে।
ZIP আগের file মুছে দেয় না; বাড়তি file থাকলে GitHub-এ হাতে delete করুন।

## Build fail হলে
Run-এর লাল ধাপটা খুলে error-এর screenshot পাঠান।

## Google developer verification
2027 থেকে ধাপে ধাপে চালু হচ্ছে। Install আটকালে জানান; free "limited distribution" account-এর ব্যবস্থা আছে।

## Gradle wrapper
এখানে wrapper-এর binary file বানানো যায়নি, তাই workflow-তে Gradle 8.10.2 pin করা আছে। পরে computer থেকে `gradle wrapper --gradle-version 8.10.2` চালিয়ে যোগ করা যাবে।
