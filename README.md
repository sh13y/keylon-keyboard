# ⌨️ Keylon

**Key + Ceylon.** An English and Sinhala keyboard for Android that will never ask you for money, mostly because I'd be billing myself.

## 📖 The origin story

I used a keyboard for a long time. We had a good relationship. I typed, it typed back.

Then one day it asked me to pay.

A reasonable person would have paid, or installed a different keyboard. I did neither. I looked at the screen, took it personally, and decided to make my own. So here we are: one mildly offended person, one new keyboard.

I made this for myself. You're welcome to use it, but remember that customer support is just me, and I'm probably typing.

## ✨ What it does

- 🇱🇰 **Sinhala two ways:** Singlish phonetic and Wijesekara
- 🔤 **English**, for when you want to sound official
- 🧮 **Does your maths:** type `50+25=` and tap the answer. No more opening the calculator like an animal
- 📏 **Converts units:** `5 km to m`
- 📋 **Clipboard history with pins**, for that account number you copy eleven times a week
- 😀 **Emoji with search**, and 🇱🇰 at the front of the line
- 🔢 **Number pad** that shows up by itself for OTPs and phone numbers
- 🎨 **Themes:** Classic, Black, Light and Neon (for people who type in nightclubs)
- ↔️ **Swipe on the space bar** to move the cursor, instead of poking the screen 14 times
- 🔠 **English text styles:** choose Unicode bold, italic, script, monospace and other styles
- 🧠 **Optional local word suggestions:** learn repeated words on-device; the lock button pauses learning

## 🔒 Privacy

Your messages are none of my business. I have my own problems.

- **Internet is used for one thing:** checking this repo for updates and downloading them. All of that lives in `Updater.java`, which never sees what you type. You can switch off the daily check.
- **No analytics, no tracking, no ads.**
- **Typed text is never sent by Keylon.** Word learning is off by default; if enabled, repeated words are saved on this device for suggestions. Incognito pauses learning, and password, email, URL, and numeric fields are never learned.
- **Clipboard history and pins live in memory only**, and vanish when Android stops the keyboard.
- **Settings are saved**, and the optional learned-word list is saved only when word learning is enabled.

The mic button hands you over to your phone's voice keyboard. That one has its own rules, and I can't vouch for its manners.

## 🗣️ Singlish crash course

Type it how you'd text it: `ammaa` → අම්මා, `oyaata` → ඔයාට

| Type | Get | Type | Get |
|---|---|---|---|
| `a` `aa` | අ ආ | `k` `kh` | ක ඛ |
| `A` `Aa` | ඇ ඈ | `g` `gh` | ග ඝ |
| `i` `ii` | ඉ ඊ | `t` `T` | ට ඨ |
| `u` `uu` | උ ඌ | `th` `Th` | ත ථ |
| `e` `ee` | එ ඒ | `d` `dh` | ඩ ද |
| `o` `oo` | ඔ ඕ | `n` `N` | න ණ |
| `ai` `au` | ඓ ඖ | `l` `L` | ල ළ |
| `R` `Ru` | ඍ ඎ | `sh` `Sh` | ශ ෂ |
| `x` | ං | `H` | ඃ |

**Fancy ones:** `nga` ඟ, `mba` ඹ, `zda` ඬ, `ndha` ඳ, `kna` ඤ, `gna` ඥ

**Wijesekara users:** you already know what you're doing. Type ෙ before the consonant, as usual. ඤ and ඥ are on the first key of the third row.

## 🛠️ Build and update

1. Once only: add the repository secrets `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD` (Settings → Secrets and variables → Actions).
2. Push a change to `main`. GitHub builds the APK and publishes it under **Releases**.
3. First install: download `keylon.apk` from Releases.
4. Open Keylon, tap **Enable keyboard**, then **Choose keyboard**.

After that the app tells you when a new build is out. Tap the notification, then **Download and install**. Android asks you to confirm, because even your own app needs a chaperone.

Never commit the signing key. Lose it and you'll be uninstalling and starting over.

## 🙈 Things it doesn't do (yet)

- No autocorrect. Optional repeated-word suggestions are local and disabled by default.
- No translation or currency conversion. Your words stay on your phone.
- English styles use Unicode characters, so their appearance depends on the app and device; they do not change the target app's font.
- No subscription. This one is staying that way.

## 🐛 Found a bug?

It's not a bug, it's a feature with confidence.

(Fine, open an issue.)
