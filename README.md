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

## 🔒 Privacy

Your messages are none of my business. I have my own problems.

- **No internet permission.** The app can't phone home. It doesn't even have a phone.
- **No analytics, no tracking, no ads.**
- **Typed text is never saved.**
- **Clipboard history and pins live in memory only**, and vanish when Android stops the keyboard.
- **Only your settings are saved** (layouts, theme, key spacing).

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

## 🛠️ Build the APK

No powerful computer needed. GitHub does the heavy lifting.

1. Upload `SinhalaKeyboard.zip` to this repo (leave it zipped).
2. Create `.github/workflows/build.yml` and paste in the build file.
3. Open the **Actions** tab and wait for the green tick. Stare at it if it helps.
4. Download **keyboard-apk**, unzip it and install `app-release.apk`.
5. Open Keylon, tap **Enable keyboard**, then **Choose keyboard**.

Android will warn you that a keyboard might collect what you type. It says that about every keyboard you install. It's not personal.

**Updating?** Uninstall the old version first. Each build is signed with a fresh debug key, and Android doesn't like surprises.

## 🙈 Things it doesn't do (yet)

- No autocorrect or word suggestions. Your spelling mistakes are fully your own work.
- No translation or currency conversion, because those need the internet.
- No subscription. This one is staying that way.

## 🐛 Found a bug?

It's not a bug, it's a feature with confidence.

(Fine, open an issue.)