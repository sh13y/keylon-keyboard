<p align="center">
  <img src="docs/banner.webp" width="100%" alt="Keylon, a free English and Sinhala keyboard. The sun goes down next to Sigiriya.">
</p>

<p align="center">
  <a href="https://github.com/sh13y/keylon-keyboard/releases/latest/download/keylon.apk"><img src="docs/download.webp" width="260" alt="Download Keylon for Android"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/price-still%20free-FFB627?style=for-the-badge&labelColor=2B2B2B" alt="Price: still free">
  <img src="https://img.shields.io/badge/ads-0-FFB627?style=for-the-badge&labelColor=2B2B2B" alt="Ads: 0">
  <img src="https://img.shields.io/badge/internet-not%20needed-FFB627?style=for-the-badge&labelColor=2B2B2B" alt="Internet: not needed">
  <img src="https://img.shields.io/badge/Android-9%20and%20up-FFB627?style=for-the-badge&labelColor=2B2B2B" alt="Android 9 and up">
</p>

# ⌨️ Keylon

**Key + Ceylon.** An English and Sinhala keyboard for Android that will never ask you for money, mostly because I'd be billing myself.

<p align="center">
  <img src="docs/typing.gif" width="300" alt="Some other keyboard writes: your free trial is over, please pay to keep typing. Keylon types mata salli naee and sends the answer: මට සල්ලි නෑ.">
  <br>
  <i>මට සල්ලි නෑ means "I have no money". It is also the business plan.</i>
</p>

**Want to try it first?** [Type on it in your browser](https://sh13y.github.io/keylon-keyboard/). Nothing to install, and it runs on the same dictionary.

**Never seen GitHub before?** This page is where the app lives. Ignore everything that looks like code and press the yellow button.

**Jump to:** [The story](#-the-origin-story) · [Install it](#-install-it) · [Type Sinhala](#-sinhala-in-two-minutes) · [What it does](#-what-it-does) · [Privacy](#-privacy) · [Questions](#-questions-nobody-asked-yet) · [The code](#-for-the-curious)

## 📖 The origin story

I used a keyboard for a long time. We had a good relationship. I typed, it typed back.

Then one day it asked me to pay.

A reasonable person would have paid, or installed a different keyboard. I did neither. I looked at the screen, took it personally, and decided to make my own. So here we are: one mildly offended person, one new keyboard.

The first version typed Sinhala with great confidence and no education. In a test of 36 everyday words it got 23 wrong, and on the Wijesekara layout it had never heard of the letter ඔ.

So I sent it to university. It came home with the 40,000 most used Sinhala words, counted by the [University of Moratuwa](https://github.com/nlpcuom/Word-Frequency-List-for-Sinhala), and now it gets more than 99 of every 100 common words right. Education is free in Sri Lanka, so charging you for it would be rude.

I made this for myself. You're welcome to use it, but remember that customer support is just me, and I'm probably typing.

## 📲 Install it

Two minutes, most of them spent telling Android that yes, you are sure.

1. On your phone, **[download keylon.apk](https://github.com/sh13y/keylon-keyboard/releases/latest/download/keylon.apk)**. It is about half a megabyte. Your last selfie was bigger.
2. Open the file and tap **Install**.
3. Open Keylon and follow its two steps: **Open keyboard list**, where you switch Keylon on, then **Choose Keylon**.

Now tap any text box and type. The **සි** / **En** key changes the language, and so does sliding on the space bar.

**Android will worry about you on the way.** Keylon doesn't come from the Play Store, so this is normal:

| Android says something like | What it means | What to do |
|---|---|---|
| "File might be harmful" | It says this about every app file, even the well-behaved ones | **Download anyway** |
| "Your phone isn't allowed to install unknown apps from this source" | Your browser has never installed an app before | **Settings**, then **Allow from this source**. You can switch it off again afterwards |
| Play Protect wants to scan the app | Google hasn't met Keylon yet | Let it scan |
| "May be able to collect all the text you type" | It says this about *every* keyboard, including the ones that want your money | Read [Privacy](#-privacy), then decide |
| "Can't start until you unlock your phone" | After a restart, Keylon waits until you're there | **OK** |
| The developer is not verified | A new rule from Google | See [Questions](#-questions-nobody-asked-yet) |

Only say yes to all of this for an app you trust. You don't have to take my word for it: every line of the code is on this page.

**Updates come by themselves.** Once a day Keylon looks here for a new version. Tap the notification, then **See the update** and **Download and install**. Android asks you to confirm, because even your own app needs a chaperone.

## 🎓 Sinhala in two minutes

You don't need to know a Sinhala keyboard. Type a word in English letters, the way it **sounds**, and Keylon writes the Sinhala. This is called Singlish.

1. **Write what you hear.** `mama` is මම.
2. **Long sound? Write the vowel twice.** `ammaa` is අම්මා.
3. **Soft sound? Add an `h`.** `t` is ට and `th` is ත. `d` is ඩ and `dh` is ද. Forgot it? `gedara` is still ගෙදර.
4. **Leave the rest to Keylon.** It knows 40,000 words, so `puluwan` is පුළුවන්, with the right ළ, and nobody had to ask.

While you type, the keys that can change the last letter light up, and other spellings wait above the keys. If Keylon guessed wrong, tap the right one. It won't be offended. That's my job.

**Try these:**

| Type | You get | Which means |
|---|---|---|
| `kohomada` | කොහොමද | How are you? |
| `aayuboovan` | ආයුබෝවන් | Hello, the polite way |
| `sthuthiyi` | ස්තුතියි | Thank you |
| `thee ekak bomuda` | තේ එකක් බොමුද | Shall we have a tea? The correct answer is yes |
| `badagini` | බඩගිනි | Hungry. Literally "stomach fire" |
| `nidimathayi` | නිදිමතයි | Sleepy. Useful in meetings |
| `mata salli naee` | මට සල්ලි නෑ | See business plan |

<details>
<summary><b>The whole alphabet</b>, for perfectionists</summary>

<br>

| Type | Get | Type | Get |
|---|---|---|---|
| `a` `aa` | අ ආ | `k` `kh` | ක ඛ |
| `ae` `aee` | ඇ ඈ | `g` `gh` | ග ඝ |
| `i` `ii` | ඉ ඊ | `t` `T` | ට ඨ |
| `u` `uu` | උ ඌ | `th` `Th` | ත ථ |
| `e` `ee` | එ ඒ | `d` `dh` `Dh` | ඩ ද ධ |
| `o` `oo` | ඔ ඕ | `n` `N` | න ණ |
| `ai` `au` | ඓ ඖ | `l` `L` | ල ළ |
| `R` `Ru` | ඍ ඎ | `sh` `Sh` | ශ ෂ |
| `x` | ං | `H` | ඃ |

**Fancy ones:** `nga` ඟ, `mba` ඹ, `zda` ඬ, `ndha` ඳ, `kna` ඤ, `gna` ඥ, `kra` ක්‍ර, `kya` ක්‍ය, `kru` කෘ

**In a hurry?** Skip the capitals. If the plain letters make no sense and the capital ones do, Keylon picks the real word. Every letter is also on its key: hold it, or slide it up. The **Guide** in the app has the whole table.

</details>

**Wijesekara users:** you already know what you're doing. Switch it on in Settings and type ෙ before the consonant, as usual. ඤ and ඥ are on the first key of the third row.

## ✨ What it does

<p align="center">
  <img src="docs/home.webp" width="160" alt="The home screen, with a field to try the keyboard">
  <img src="docs/themes.webp" width="160" alt="The theme gallery">
  <img src="docs/guide.webp" width="160" alt="The guide: type kohomadha, get කොහොමද">
  <img src="docs/gestures.webp" width="160" alt="The gestures, each with its own switch">
</p>

**Typing**

- 🇱🇰 **Sinhala two ways:** Singlish (type it the way it sounds) and Wijesekara, the Sri Lankan standard
- 📖 **A dictionary of 40,000 Sinhala words.** `ganga` could be spelled three ways, so Keylon looks it up and writes ගඟ
- 💡 **Suggestions** while you type, and optional auto-correction for Sinhala. One backspace undoes it, no hard feelings
- 🔤 **English**, for when you want to sound official
- ⚡ **Text shortcuts:** `gm` and space becomes "Good morning!", so you can look awake
- 🧠 **Your own words:** add names and slang, or let it learn the words you repeat (off by default)

**Tools**

- 👆 **Gestures:** slide on the space bar to change the language, hold it to move the cursor instead of poking the screen 14 times, slide left across the keys to delete a word, slide down to get it back
- 📋 **Clipboard history with pins**, for that account number you copy eleven times a week. Hold a clip to pin or delete it, or switch the whole thing off
- 😀 **Emoji with search** in English, Singlish and Sinhala, and 🇱🇰 at the front of the line
- 🎭 **Emoji packs to download:** Android, Windows, Twitter, the old blobs and OpenMoji. Or bring your own font file
- 🏷️ **Word stickers**, ready-made or from whatever you just typed
- ✏️ **Text editor** with arrows, select, copy, cut, paste, undo and redo
- 🧮 **Does your maths:** type `50+25=` and tap the answer. No more opening the calculator like an animal
- 📏 **Converts units:** `5 km to m`
- 🔢 **Number pad** that shows up by itself for OTPs and phone numbers
- 🔠 **English text styles:** bold, italic, script, monospace and other Unicode styles
- 🕶️ **Private mode:** nothing is remembered while it is on

<p align="center">
  <img src="docs/panels.webp" width="100%" alt="The emoji page, the clipboard with a pinned phone number, and the text editor">
</p>

**Looks**

- 🎨 **About 60 themes:** plain, gradients, moving colours (for people who type in nightclubs), drawn Sri Lankan scenes, or your own photo
- 📐 **Resize everything:** height, gaps, one-handed padding, number row, emoji row
- 🧰 **Your own toolbar:** pick the tools that sit above the keys

<p align="center">
  <img src="docs/looks.webp" width="100%" alt="Nine of the themes, from plain grey keys to neon and Sri Lankan scenes">
</p>

## 🔒 Privacy

Your messages are none of my business. I have my own problems.

- **Internet is used for two things:** checking this repo for updates, and downloading an emoji pack when you tap one. All of that lives in [`Updater.java`](app/src/main/java/lk/offline/keyboard/Updater.java), which never sees what you type. You can switch off the daily check.
- **No analytics, no tracking, no ads.**
- **Typed text is never sent by Keylon.** Word learning is off by default. If you switch it on, repeated words are saved on this phone for suggestions. Private mode pauses it, and passwords, e-mail addresses, URLs and numbers are never learned.
- **Clipboard history lives in memory only**, and vanishes when Android stops the keyboard. Clips that you pin are saved on this phone, because a pin that falls out is not a pin.
- **Also saved on this phone:** your settings, shortcuts, own words and recent emoji.
- **Backup** writes all of that into one file in the place you choose: when you tap it, or once a day if you switch that on. The clipboard history is not in it.

Two buttons hand you over to somebody else. The mic opens your phone's voice keyboard, and Translate opens your phone's translate app with your text. Those have their own rules, and I can't vouch for their manners.

## 🤔 Questions nobody asked yet

**Is it really free?** Yes. No Premium, no trial, no "unlock this theme for a small fee".

**What's the catch?** The customer support. See the origin story.

**Does it work without internet?** Yes. Only updates and emoji packs need it.

**Can I have the iPhone or WhatsApp emoji?** Those belong to companies with more lawyers than I have commits, so Keylon only offers packs whose makers give them away. If you have another emoji font file, Keylon can use it: **Emoji → Your font**. Either way, only your keyboard changes. Your friends see whatever their own phone draws.

**It wrote the wrong word.** Tap the right one above the keys. If it keeps happening, [tell me the word](https://github.com/sh13y/keylon-keyboard/issues/new?template=wrong-word.yml) and I'll have a word with it.

**How do I get my old keyboard back?** Hold the **සි** / **En** key and pick it from the list. We can all still be friends.

**My phone says the developer is not verified.** During 2027 Google starts asking everyone who makes Android apps to register, and phones hold back the apps of people who haven't. If yours does that, Android has [an official way to allow it](https://support.google.com/android/answer/17588095). It makes you wait 24 hours first, in case somebody is talking you into something. A good rule for any app: never do this because a person on the phone told you to.

**Is there an iPhone version?** That's a different island.

## 🔧 For the curious

Plain Java, no libraries, and the whole app is smaller than one photo of your lunch.

**How a word gets typed**

1. You press `p` `u` `l` `u` `w` `a` `n`.
2. [`Translit.java`](app/src/main/java/lk/offline/keyboard/Translit.java) works out what those letters could mean. Here that is පුලුවන්, which looks fine and is wrong.
3. [`Lexicon.java`](app/src/main/java/lk/offline/keyboard/Lexicon.java) looks for a real word that sounds the same and finds පුළුවන්.
4. [`KeyboardService.java`](app/src/main/java/lk/offline/keyboard/KeyboardService.java) puts it in your chat, and the runners-up go above the keys.

All of that happens on your phone, before you reach the next key.

**Where things are**

| File | Its job |
|---|---|
| [`KeyboardView.java`](app/src/main/java/lk/offline/keyboard/KeyboardView.java) | Draws every key, and feels your fingers |
| [`Wijesekara.java`](app/src/main/java/lk/offline/keyboard/Wijesekara.java) | The other way to type Sinhala |
| [`Theme.java`](app/src/main/java/lk/offline/keyboard/Theme.java), [`Pictures.java`](app/src/main/java/lk/offline/keyboard/Pictures.java) | The looks. Sigiriya lives in the second one |
| [`Updater.java`](app/src/main/java/lk/offline/keyboard/Updater.java) | The only file that goes on the internet |
| [`EmojiPacks.java`](app/src/main/java/lk/offline/keyboard/EmojiPacks.java) | The emoji packs: where they are, whose they are, and a fingerprint so nobody can swap them |
| [`SinhalaTest.java`](app/src/test/java/lk/offline/keyboard/SinhalaTest.java) | Words that must never come out wrong again |
| [`docs/`](docs) | The pictures on this page, and [the website](https://sh13y.github.io/keylon-keyboard/). Its [`engine.js`](docs/site/engine.js) is a translation of `Translit.java` and `Lexicon.java`. After changing those, run [`docs/site/check/compare.sh`](docs/site/check/compare.sh): it types 7,235 words on both and complains if they disagree |
| [`tools/`](tools) | Small programs that make the dictionary (`MakeLexicon.java`) and the emoji list (`make_emoji.py`). Misspelled words go in `misspelled.txt` |

**Build it yourself**

You need JDK 17, the Android SDK and Gradle 8.9 or a newer 8.

```
gradle testDebugUnitTest assembleDebug
```

The app lands in `app/build/outputs/apk/debug`. It is signed with your own key, so Android won't put it over the released one. Make a backup in the app, uninstall that one, then install yours.

**How a release happens**

Push to `main`. GitHub runs the tests, builds the app, signs it and puts it under [Releases](https://github.com/sh13y/keylon-keyboard/releases). Every phone with Keylon hears about it within a day. Changes to this page or its pictures don't count.

- **The version counts itself.** `v111` is build 111: 100 plus the number of times GitHub has run the build. The app calls it `4.0.111`. The `4.0` is for humans and is changed by hand in `app/build.gradle`. The last number is for phones, and it only goes up.
- **The last commit message becomes the "what's new" text**, also inside the app. Write it for people. Somebody's aunt will read "asdf fix".
- **Never rename `build.yml`.** GitHub would start counting at 1 again, and phones refuse to go back in time.
- **Never commit the signing key.** Lose it and you'll be uninstalling and starting over. GitHub has it as the secrets `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD` (Settings → Secrets and variables → Actions).

## 🙈 Things it doesn't do (yet)

- Auto-correction is for Sinhala only, and off by default. Your English typos are your own.
- No glide typing.
- No currency conversion, because that would need the internet, and see above.
- English styles use Unicode characters, so their appearance depends on the app and device; they do not change the target app's font.
- No subscription. This one is staying that way.

## 🙏 Standing on shoulders

- Sinhala words: [A Word Frequency List for Sinhala](https://github.com/nlpcuom/Word-Frequency-List-for-Sinhala) by A. Fernando and G. Dias, National Languages Processing Centre, University of Moratuwa, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Shortened to 40,000 words, with common misspellings moved to the right word and some spoken words added.
- Fonts: [Urbanist](https://github.com/coreyhu/Urbanist) by Corey Hu in the app and [Inter](https://github.com/rsms/inter) by Rasmus Andersson on the keys (shortened to Latin letters), both SIL Open Font License 1.1.
- On the website also [Abhaya Libre](https://github.com/mooniak/abhaya-libre-font) by Mooniak and [Noto Sans Sinhala](https://github.com/notofonts/sinhala) by Google, both SIL Open Font License 1.1, and the outline of the island from [Natural Earth](https://www.naturalearthdata.com), public domain.
- Icons of the emoji groups: [Material Icons](https://github.com/google/material-design-icons) by Google, Apache License 2.0, resized.
- Emoji packs, and the little 😍 that stands for each: [Noto Color Emoji](https://github.com/googlefonts/noto-emoji) by Google and [Blobmoji](https://github.com/C1710/blobmoji) by Constantin A., SIL Open Font License 1.1. [Fluent Emoji](https://github.com/microsoft/fluentui-emoji) by Microsoft, [as a font](https://github.com/tetunori/fluent-emoji-webfont) by tetunori, MIT License. [Twemoji](https://github.com/jdecked/twemoji) by Twitter, Inc and other contributors, [as a font](https://github.com/JoeBlakeB/ttf-twemoji) by JoeBlakeB, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). [OpenMoji](https://openmoji.org) by HfG Schwäbisch Gmünd, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
- Emoji names: Unicode 16.0, Unicode License v3.
- Wijesekara layout: SLS 1134, with three keys moved to fit a phone.

The licence texts are in [`licenses/`](licenses).

## 📜 Licence

[MIT](LICENSE). Use it, change it, share it, just keep my name in it. If it breaks, you get to keep both pieces.

The Sinhala word list, the fonts, the emoji and their names, and the emoji group icons belong to the people above and keep their own licences.

## 🐛 Found a bug?

It's not a bug, it's a feature with confidence.

(Fine, [open an issue](https://github.com/sh13y/keylon-keyboard/issues/new/choose).)
