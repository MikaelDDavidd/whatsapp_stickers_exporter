# whatsapp_stickers_exporter

A flutter plugin that exports stickers to WhatsApp.

Supports iOS and Android.

Supports both static and animated stickers.

Tested on iOS and Android.

## Example

See an Android/iOS app utilizing this package here: https://github.com/star-39/msb_app,

which, including this package, is part of the [moe-sticker-bot](https://github.com/star-39/moe-sticker-bot) project.

### Install From Asset
Add your image to flutter assets.
```yaml
flutter:
   assets:
     - images/01_Cuppy_smile.webp
     - images/02_Cuppy_lol.webp
     - images/03_Cuppy_rofl.webp
     - images/tray_Cuppy.png
```

```dart
//This somehow confusing list of list data type is to make sure stickers exported to 
//platform will preserve their order.
//['sticker path', 'emoji', 'emoji(optional)', 'emoji(optional)', 'emoji(optional)']
const stickerAssets = [
    ['images/01_Cuppy_smile.webp', '☕', '🙂'],
    ['images/02_Cuppy_lol.webp', '😄', '😀'],
    ['images/03_Cuppy_rofl.webp', '😄', '😀'],
];

List<List<String>> stickerSet = [];

for (var s in stickerAssets) {
    var stickerObject = <String>[];
    stickerObject.add(WhatsappStickerImage.fromAsset(s[0]).path);
    stickerObject.addAll(s.sublist(1, s.length));
    stickerSet.add(stickerObject);
}

var trayImage =
    WhatsappStickerImage.fromAsset("images/tray_Cuppy.png").path;

var exporter = WhatsappStickersExporter();
try {
    await exporter.addStickerPack(
        "my_identifier", //identifier
        "my_name", //name
        "my_author", //publisher
        trayImage, //trayImage
        "", //publisherWebsite
        "", //privacyPolicyWebsite
        "", //licenseAgreementWebsite
        false, //animatedStickerPack
        stickerSet);
} catch (e) {
    log(e.toString());
}
```

### Install From Remote File

```dart
const animatedAssets = [
    ['01_SendingLove.webp', "💕", "😘", "❤️"],
    ["02_WellDoThisTogether.webp", "✊", "💪", "🙏"],
    ["03_Heart.webp", "❤️", "😘", "💕"]
];

var appDir = await getApplicationDocumentsDirectory();
var ssDir = Directory('${appDir.path}/stickers');
await ssDir.create(recursive: true);

final dio = Dio();
final downloads = <Future>[];

for (var a in animatedAssets) {
    downloads.add(
    dio.download(
        'https://github.com/WhatsApp/stickers/raw/main/iOS/WAStickersThirdParty/${a[0]}',
        '${ssDir.path}/${a[0]}',
    ),
    );
}
downloads.add(dio.download("https://github.com/WhatsApp/stickers/raw/main/iOS/WAStickersThirdParty/tray_TogetherAtHome.png",
    '${ssDir.path}/tray.png'));

await Future.wait(downloads);

List<List<String>> stickerSet = [];

for (var s in animatedAssets) {
    var stickerObject = <String>[];
    stickerObject
        .add(WhatsappStickerImage.fromFile('${ssDir.path}/${s[0]}').path);
    stickerObject.addAll(s.sublist(1, s.length));
    stickerSet.add(stickerObject);
}

var trayImage =
    WhatsappStickerImage.fromFile('${ssDir.path}/tray.png').path;

var exporter = WhatsappStickersExporter();
try {
    await exporter.addStickerPack(
        "my_identifier", //identifier
        "My Title", //name
        "my publisher", //publisher
        trayImage, //trayImage
        "", //publisherWebsite
        "", //privacyPolicyWebsite
        "", //licenseAgreementWebsite
        true, //animatedStickerPack
        stickerSet);
} catch (e) {
    log(e.toString());
}
```

## Sticker sounds

Since December 10th, 2026 WhatsApp lets third-party sticker apps attach a sound to each sticker
([official docs](https://github.com/WhatsApp/stickers/wiki/Sticker-Sounds)). Pass `stickerSounds`, a list parallel to
`stickers`, with the sound path of each sticker or `null` for none:

```dart
await WhatsappStickersExporter().addStickerPack(
  identifier, name, publisher, trayImage, null, null, null, false,
  [
    ['file://$dir/s1.webp', '😀'],
    ['file://$dir/s2.webp', '😂'],
    ['file://$dir/s3.webp', '😎'],
  ],
  stickerSounds: ['file://$dir/s1.opus', null, 'file://$dir/s3.m4a'],
);
```

* Formats: Ogg Opus (`.opus`, recommended) or AAC in MP4 (`.m4a`). Mono, up to 10 s and 256 KB.
* WhatsApp rejects the whole pack if one sound is invalid, so the plugin checks size, duration, container and (for
  `.m4a`) the edit list before sending, and throws `WhatsappStickersInvalidSoundException`.
* Needs WhatsApp Android 2.26.48.10+ or iOS 2.26.48.23+. Older versions add the pack without sound.
* Encode with ffmpeg:

```bash
ffmpeg -i in.wav -ac 1 -af "loudnorm,aresample=48000:async=1:first_pts=0" -c:a libopus -b:a 32k -map_metadata -1 s1.opus
ffmpeg -i in.wav -ac 1 -af loudnorm -c:a aac -b:a 64k -use_editlist 0 -map_metadata -1 s1.m4a
```

Android serves each sound to WhatsApp under a short alias (`sound_<index>.opus`) because WhatsApp limits sound file
names to 128 characters and the plugin stores files as encoded paths. Packs without sounds work exactly as before.

## Notes

* Please refer to https://github.com/WhatsApp/stickers/tree/main/Android#sticker-art-and-app-requirements for sticker restrictions, such as image size and amount limits.

* Please note that this plugin does not do any image format conversion or validation, image you feed must complies with WhatsApp's restrictions.

* If you are building for iOS, make sure `whatsapp://` scheme is being added to your `Info.plist`:

```xml
<key>LSApplicationQueriesSchemes</key>
<array>
    <string>whatsapp</string>
</array>
```


## License
BSD License

See also: https://github.com/WhatsApp/stickers/blob/main/LICENSE

### Credits
https://github.com/applicazza/whatsapp_stickers for some code base.
