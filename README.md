# FireExtinguisher

This fork of FireFrame installs as **FireExtinguisher** (`com.fireframe.personal`) alongside upstream FireFrame. Version **1.5.0** uses the approved clean home layout:

- A circular profile icon at top left, with no adjacent name or slogan.
- A 12-hour clock and day/month/date at top right.
- Film year, a large title, genre when available, and a short synopsis on the left.
- A horizontally scrollable row of five movie posters on the right. A gold rounded outline marks the selected film, and its details update as focus moves. The row stays clipped to its own panel so the last posters cannot cover the description. Padded card slots keep selected corners and shadows visible.
- A compact icon-only dock containing six recently used apps, followed by All Apps and Settings. App focus smoothly changes the background to the app’s brand color or icon palette; movie focus uses a subdued black-to-blue background.
- An alphabetical All Apps grid with original-color icons and labels, including FireExtinguisher itself. Its own tile returns Home and is excluded from the recent-app dock.

![FireExtinguisher 1.5.0: selected film description on the left, scrollable posters on the right, and icon-only app dock](docs/fireextinguisher-home.png)

**New movies** reads catalog listing metadata from HDHub and 4KHDHub, filters out series, trailers and events, combines duplicate title/year pairs, and alternates each site's listing order to select five movies. These are newly listed uploads, not a claim about theatrical release order or popularity. The app fetches listing pages, poster images, and visible synopsis text from catalog detail pages; it does not resolve download or stream links. Selecting a card opens CinemaHQ; search for the displayed title there because that app does not advertise a title deep link. The shelf is discovery content, not Prime Video or Netflix watch history, and no viewing progress is invented.

The catalog, synopses and resized posters are cached locally and refreshed every six hours when the launcher is shown. The first refresh after upgrading also adds descriptions to the older cache. A failed description request preserves an existing cached synopsis; missing descriptions are omitted. If one listing source fails, the other still works; if both fail, the last good catalog remains visible. An initial failure shows an unavailable state. Provider website changes can require parser updates. Usage access orders app icons; a playback notification listener is no longer needed. Weather, remote wallpapers and automatic update checks remain off by default. The updater points at this fork.

`./build.sh` builds with your local signing key. `./fireframe.sh install <ip>` installs Personal, enables usage access, and disables the original FireFrame to avoid competing Home-button watchers. No streaming apps are disabled. `./fireframe.sh personal-undo <ip>` disables Personal, removes its usage/listener access, and restores the original FireFrame if it was enabled before installation. Keep `key.jks` private for updates. Build and pure Java parser checks: `./build.sh` and `./test.sh`.

### Copy-and-paste prompt: install from router discovery to completion

Paste the following into Codex, Claude Code, or another assistant that can use your computer’s terminal and browser. Your computer and Fire TV must be on the same local network. Router sign-in and the Fire TV debugging authorization require your participation. Replace the optional fields if you know them; otherwise the assistant should help discover them. Enter router passwords directly in the router’s local sign-in page rather than pasting them into the chat.

```text
Install FireExtinguisher from this fork, using the complete personal UI:
https://github.com/Bazing89/FireExtinguisher
Branch: main

Optional information:
- Computer operating system: <macOS / Linux / Windows / discover it>
- Router address: <known address / discover it>
- Fire TV device name, model, or MAC address: <known details / unknown>
- Fire TV IP address: <known address / discover it>

Carry this through from finding my Fire TV to a working installation. Read the
repository instructions and scripts before running them. Explain any manual step
clearly and continue after I complete it. Use the real addresses found on my
network, not addresses copied from a previous installation.

1. Identify my active local network and its default gateway using the tools for
   my computer's OS. Open the gateway's local router administration page. Let
   me sign in directly if necessary. In Connected Devices, Clients, or DHCP
   Leases, find my Amazon Fire TV and record its current IP address. If the
   router page is unavailable, help me find the address on the Fire TV under
   Settings > My Fire TV > About > Network. If several devices could match,
   confirm the target with me before making changes. Do not change router
   settings, expose ADB to the internet, or disconnect any device from Wi-Fi.

2. Help me check the Fire TV model and Fire OS version. This app requires an
   Android-based Fire TV; stop and explain if it runs Vega OS. Help me enable
   Developer Options by selecting the device name in Settings > My Fire TV >
   About seven times, then enable ADB debugging under Developer Options.

3. Clone https://github.com/Bazing89/FireExtinguisher and check out
   main, or reuse a suitable checkout without overwriting
   local work. Read README.md, build.sh, test.sh, and fireframe.sh. Use this
   fork's source, package com.fireframe.personal, and FireExtinguisher branding.
   Do not install upstream FireFrame or assume an existing APK is current.

4. Check for Git, a shell compatible with the scripts, Java 17, adb, and the
   Android SDK. Install or help me install missing dependencies for my OS.
   build.sh currently uses platforms;android-34 and build-tools;34.0.0, plus
   platform-tools for adb. On Windows, use a suitable Bash/WSL environment and
   ensure adb can reach the Fire TV from that environment. Configure JAVA_HOME
   and ANDROID_HOME or ANDROID_SDK_ROOT as needed. Explain any SDK license
   acceptance that needs my action.

5. Connect with adb connect <fire-tv-ip>:5555. Tell me to accept the on-screen
   debugging prompt and choose Always allow from this computer if I trust it.
   Verify the device is authorized and confirm its model with adb before
   installing. If unauthorized or offline, troubleshoot the connection rather
   than switching to another device.

6. Run ./test.sh and ./build.sh from the checked-out branch. Keep the generated
   key.jks private and preserve it for future updates. If an existing install
   uses a different signing key, explain the update conflict before doing
   anything that could remove the existing app or its saved settings.
   Install the fresh build with ./fireframe.sh install <fire-tv-ip>.
   The script accepts the IP without :5555. It configures usage access and
   Home-button handling, and disables an installed original FireFrame to avoid
   competing launchers. Keep my streaming apps and Amazon services enabled;
   do not run debloat or change unrelated TV, audio, privacy, or router settings.

7. Verify FireExtinguisher appears in Fire TV Applications with its extinguisher
   icon, launches successfully, and returns when I press Home. Check the profile
   icon, 12-hour clock and date, left-hand film description, gold selection
   outline, and all five posters. Scroll to the last two films and confirm
   posters stay inside the right-hand panel without covering the description.
   Check the recent-app dock, app-color background changes, All Apps with
   original-color icons and labels, and Settings. Let me know when to use the
   remote for checks that cannot be verified from the terminal.

8. Explain that New movies is catalog discovery data refreshed every six hours
   when Home is shown, not Prime Video or Netflix watch history. Missing genres
   or descriptions may be omitted. Selecting a film opens an already-installed
   CinemaHQ, where I must search for the title; it does not start playback or
   install CinemaHQ. If catalog access fails, inspect diagnostics and preserve
   cached data rather than claiming the feed works.

9. If I am ready for a brief interruption, restart the Fire TV and verify that
   Home still returns to FireExtinguisher after startup. Otherwise report the
   restart check as pending. Check for app crashes and report what passed,
   what could not be tested, the installed version, and the source branch.
   Show the rollback command: ./fireframe.sh personal-undo <fire-tv-ip>.
   Explain that rollback disables this personal launcher and restores an
   original FireFrame only if it was previously enabled. It does not uninstall
   streaming apps. Finally disconnect this computer's ADB session with
   adb disconnect <fire-tv-ip>:5555; leave the Fire TV connected to Wi-Fi.
```

This prompt installs the launcher. Optional debloating and changes to a separate television’s input, Wi-Fi, or remote audio setup are separate tasks.

Branding: the app label, settings, launch screen and foreground-service text use **FireExtinguisher**. Both Fire TV Applications and this launcher's All Apps library show the extinguisher icon. Its own tile returns Home and is excluded from the recent-app dock. The package ID stays `com.fireframe.personal` so installation updates the existing app and keeps settings.

Launcher assets were generated with the built-in imagegen tool. Icon prompt: a centered bright red extinguisher with silver handle, black hose and white flame label on a dark navy/electric-blue rounded square, no text, generous safe margins, readable at 48px. Banner prompt: matching extinguisher on the left of a 16:9 navy/blue background, exact single-line white wordmark “FireExtinguisher” on the right, readable as a 320×180 TV tile. Files: `app/res/drawable-nodpi/launcher_icon.png` and `app/res/drawable-nodpi/launcher_banner.png`.

Avatar: edited with the built-in imagegen tool from the supplied image. Prompt: preserve the black faceless glitch silhouette and cyan/magenta details, remove watermark and pencil badge, and replace the entire backdrop with pure white. Asset: `app/res/drawable/profile_avatar.png`.
