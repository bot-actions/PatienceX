# PatienceX

PatienceX is a native Windows Klondike solitaire game built with WPF. It features draw-one and draw-three games, animated card dragging and stock deals, expanded face-up tableau spacing, strategic hints, win and no-more-moves detection, deterministic game seeds, undo, scoring, a timer, and a custom card-table interface.

## Build and run

On Windows, install the .NET 8 SDK and run:

```powershell
dotnet run
```

To publish a self-contained 64-bit Windows build:

```powershell
dotnet publish -c Release -r win-x64 --self-contained true
```

## Android

The Android app is in the `android` directory and can be opened in Android Studio. The prebuilt APK is `PatienceX.apk` in the repository root and supports Android 5.0 (API 21) and later.

On a phone, tap a card and then its destination pile, or drag the card onto a pile. Use **Undo**, **Hint**, and **New** at the top of the screen.

## Controls

- Click the stock to draw or recycle cards.
- Select a card or face-up sequence, then click a legal destination.
- Double-click a movable card to send it to its foundation when possible.
- Use **F2** for a new game, **H** for a hint, and **Ctrl+Z** to undo.
- Choose draw-one or draw-three from the **Game** menu.
- Choose **View > Theme** to switch between dark and light appearance. Dark mode is the default, and your choice is saved for future launches.
