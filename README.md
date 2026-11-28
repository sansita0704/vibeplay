# VibePlay

VibePlay is a dark, Swing-based desktop video player powered by VLCJ. It supports local video selection, playlist management, playback controls, seeking, volume, full-screen mode, keyboard shortcuts, error handling, and automatic next-video playback.

## Branding

The application logo is available at `src/main/resources/logo.svg`. For the Finder/Dock icon, export the final square logo artwork as `src/main/resources/logo.png`, then use `scripts/package-macos.sh`. macOS requires an `.icns` file for application bundle icons; the script creates that file and passes it to `jpackage`.

## Requirements

- Java 17 or newer
- Maven 3.8+
- VLC Media Player installed on the machine running the application

## Build and run

```bash
mvn clean package
java -jar target/vibeplay-1.0.0.jar
```

The shaded JAR contains the Java dependencies. VLC itself remains a native runtime requirement.

## Windows installer

Build on Windows with a JDK that includes `jpackage`:

```powershell
jpackage --name VibePlay --input target --main-jar vibeplay-1.0.0.jar --main-class com.vibeplay.Main --type exe --win-shortcut --win-menu --icon vibeplay.ico
```

Native installers must be built on their target operating system.

## macOS app bundle

Export the logo shown in the project as a square PNG named `logo.png` under `src/main/resources/`, then run:

```bash
chmod +x scripts/package-macos.sh
./scripts/package-macos.sh
open dist/VibePlay.app
```

The resulting `dist/VibePlay.app` can be dragged to the Desktop or Applications folder. If an older icon is cached, remove the old app bundle before opening the newly generated one.
