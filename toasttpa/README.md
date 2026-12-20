# ToastTPA 1.3.0

Client-side Fabric mod for Minecraft 1.21.11. Install Fabric Loader, Fabric API
for 1.21.11, and the remapped ToastTPA JAR in the Minecraft `mods` folder.
Java 21 is required. The server must support the `/tpa` command.

## Using ToastTPA

- Press Right Shift to open the friend list. Add, search, favorite, select, or
  remove friends there. The TPA button sends a request to that friend.
- The apostrophe key sends a request to the selected friend. Both keys can be
  changed in Minecraft's Controls menu.
- Open Design to choose a preset, edit colors, adjust spacing and size, and
  control animation. Profiles can store up to 20 named designs. Theme codes
  can be copied and pasted between installations.
- Friends already on the server use their available skins. Optional offline
  heads use Minecraft's profile services and send player names to those
  services when enabled. This option is off by default. If a lookup fails,
  the list shows an initial.

Existing friend and keybinding settings remain in place. Design settings
are stored in `config/toasttpa-design.txt`, and older saved designs are
migrated into the profile list. Theme codes exclude the offline-head setting.

## Build

Use Java 21 and Gradle 9.2.1 to run `gradle clean build` in this directory.
The remapped JAR is in `build/libs`. The GitHub Actions workflow verifies its
metadata, classes, and translations before uploading the JAR.
