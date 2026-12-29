# Offline Sinhala Keyboard

## Build the APK free on GitHub (works from a phone browser)
1. Sign in at github.com and create a new repository (private is fine).
2. Add file > Upload files > upload SinhalaKeyboard.zip (do not unzip) > Commit.
3. Add file > Create new file, name it `.github/workflows/build.yml`, paste the contents of build.yml > Commit.
4. Open the Actions tab, wait for the run to get a green tick, open it, download "keyboard-apk".
5. Unzip it, tap app-release.apk, allow installing from that source.
6. Open the app: Enable keyboard, then Choose keyboard.

Or open the unzipped folder in Android Studio and use Build > Build APK(s).

## Typing Sinhala
a අ  aa ආ  A/ae ඇ  Aa/aee ඈ  i ඉ  ii ඊ  u උ  uu ඌ  e එ  ee ඒ  o ඔ  oo ඕ  ai ඓ  au ඖ
k ක  kh ඛ  g ග  gh ඝ  ch ච  j ජ  t ට  d ඩ  th ත  dh ද  n න  N ණ  p ප  b බ  m ම
y ය  r ර  l ල  L ළ  w/v ව  s ස  sh ශ  Sh ෂ  h හ  f ෆ  GN ඥ  KN ඤ  x ං  H ඃ
nng ඟ  nnd ඬ  nndh ඳ  mmb ඹ  R ෘ

## Signing
The APK is signed with a debug key made fresh on each GitHub build. To install a newer
build, uninstall the old one first. The keyboard is for sideloading, not the Play Store.
