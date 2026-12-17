
package moe.star39.whatsapp_stickers_exporter;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.util.Log;
import android.text.TextUtils;
import android.util.Patterns;
import android.webkit.URLUtil;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;

class StickerPackValidator {
    private static final int STICKER_FILE_SIZE_LIMIT_KB = 100;
    static final int EMOJI_MAX_LIMIT = 3;
    private static final int EMOJI_MIN_LIMIT = 1;
    private static final int IMAGE_HEIGHT = 512;
    private static final int IMAGE_WIDTH = 512;
    private static final int STICKER_SIZE_MIN = 3;
    private static final int STICKER_SIZE_MAX = 30;
    private static final int CHAR_COUNT_MAX = 128;
    private static final long ONE_KIBIBYTE = 8 * 1024;
    private static final int TRAY_IMAGE_FILE_SIZE_MAX_KB = 50;
    private static final int TRAY_IMAGE_DIMENSION_MIN = 24;
    private static final int TRAY_IMAGE_DIMENSION_MAX = 512;
    private static final long SOUND_FILE_SIZE_MAX_BYTES = 256 * 1024;
    private static final long SOUND_DURATION_MAX_MS = 10 * 1000;
    private static final long OPUS_SAMPLE_RATE = 48000;
    private static final String SOUND_OPUS_EXTENSION = ".opus";
    private static final String SOUND_M4A_EXTENSION = ".m4a";
    private static final String PLAY_STORE_DOMAIN = "play.google.com";
    private static final String APPLE_STORE_DOMAIN = "itunes.apple.com";


    /**
     * Checks whether a sticker pack contains valid data
     */
    static void verifyStickerPackValidity(@NonNull Context context, @NonNull StickerPack stickerPack) throws InvalidPackException {
        if (TextUtils.isEmpty(stickerPack.identifier)) {
            throw new InvalidPackException(InvalidPackException.EMPTY_STRING, "sticker pack identifier is empty");
        }
        if (stickerPack.identifier.length() > CHAR_COUNT_MAX) {
            throw new InvalidPackException(InvalidPackException.STRING_TOO_LONG, "sticker pack identifier cannot exceed " + CHAR_COUNT_MAX + " characters");
        }
        checkStringValidity(stickerPack.identifier);
        if (TextUtils.isEmpty(stickerPack.publisher)) {
            throw new InvalidPackException(InvalidPackException.EMPTY_STRING, "sticker pack publisher is empty, sticker pack identifier:" + stickerPack.identifier);
        }
        if (stickerPack.publisher.length() > CHAR_COUNT_MAX) {
            throw new InvalidPackException(InvalidPackException.STRING_TOO_LONG,"sticker pack publisher cannot exceed " + CHAR_COUNT_MAX + " characters, sticker pack identifier:" + stickerPack.identifier);
        }
        if (TextUtils.isEmpty(stickerPack.name)) {
            throw new InvalidPackException(InvalidPackException.EMPTY_STRING,"sticker pack name is empty, sticker pack identifier:" + stickerPack.identifier);
        }
        if (stickerPack.name.length() > CHAR_COUNT_MAX) {
            throw new InvalidPackException(InvalidPackException.STRING_TOO_LONG,"sticker pack name cannot exceed " + CHAR_COUNT_MAX + " characters, sticker pack identifier:" + stickerPack.identifier);
        }
        if (TextUtils.isEmpty(stickerPack.trayImageFile)) {
            throw new InvalidPackException(InvalidPackException.EMPTY_STRING,"sticker pack tray id is empty, sticker pack identifier:" + stickerPack.identifier);
        }
        if (!TextUtils.isEmpty(stickerPack.androidPlayStoreLink) && !isValidWebsiteUrl(stickerPack.androidPlayStoreLink)) {
            throw new InvalidPackException(InvalidPackException.INVALID_URL,"Make sure to include http or https in url links, android play store link is not a valid url: " + stickerPack.androidPlayStoreLink);
        }
        if (!TextUtils.isEmpty(stickerPack.androidPlayStoreLink) && !isURLInCorrectDomain(stickerPack.androidPlayStoreLink, PLAY_STORE_DOMAIN)) {
            throw new InvalidPackException(InvalidPackException.INVALID_URL,"android play store link should use play store domain: " + PLAY_STORE_DOMAIN);
        }
        if (!TextUtils.isEmpty(stickerPack.iosAppStoreLink) && !isValidWebsiteUrl(stickerPack.iosAppStoreLink)) {
            throw new InvalidPackException(InvalidPackException.INVALID_URL,"Make sure to include http or https in url links, ios app store link is not a valid url: " + stickerPack.iosAppStoreLink);
        }
        if (!TextUtils.isEmpty(stickerPack.iosAppStoreLink) && !isURLInCorrectDomain(stickerPack.iosAppStoreLink, APPLE_STORE_DOMAIN)) {
            throw new InvalidPackException(InvalidPackException.INVALID_URL,"iOS app store link should use app store domain: " + APPLE_STORE_DOMAIN);
        }
        if (!TextUtils.isEmpty(stickerPack.licenseAgreementWebsite) && !isValidWebsiteUrl(stickerPack.licenseAgreementWebsite)) {
            throw new InvalidPackException(InvalidPackException.INVALID_URL,"Make sure to include http or https in url links, license agreement link is not a valid url: " + stickerPack.licenseAgreementWebsite);
        }
        if (!TextUtils.isEmpty(stickerPack.privacyPolicyWebsite) && !isValidWebsiteUrl(stickerPack.privacyPolicyWebsite)) {
            throw new InvalidPackException(InvalidPackException.INVALID_URL,"Make sure to include http or https in url links, privacy policy link is not a valid url: " + stickerPack.privacyPolicyWebsite);
        }
        if (!TextUtils.isEmpty(stickerPack.publisherWebsite) && !isValidWebsiteUrl(stickerPack.publisherWebsite)) {
            throw new InvalidPackException(InvalidPackException.INVALID_URL,"Make sure to include http or https in url links, publisher website link is not a valid url: " + stickerPack.publisherWebsite);
        }
        if (!TextUtils.isEmpty(stickerPack.publisherEmail) && !Patterns.EMAIL_ADDRESS.matcher(stickerPack.publisherEmail).matches()) {
            throw new InvalidPackException(InvalidPackException.INVALID_EMAIL,"publisher email does not seem valid, email is: " + stickerPack.publisherEmail);
        }
        try {
            final byte[] bytes = StickerPackLoader.fetchStickerAsset(stickerPack.identifier, stickerPack.trayImageFile, context);
            if (bytes.length > TRAY_IMAGE_FILE_SIZE_MAX_KB * ONE_KIBIBYTE) {
                throw new InvalidPackException(InvalidPackException.INCORRECT_IMAGE_SIZE,"tray image should be less than " + TRAY_IMAGE_FILE_SIZE_MAX_KB + " KB, tray image file: " + stickerPack.trayImageFile);
            }
            Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (bitmap.getHeight() > TRAY_IMAGE_DIMENSION_MAX || bitmap.getHeight() < TRAY_IMAGE_DIMENSION_MIN) {
                throw new InvalidPackException(InvalidPackException.INCORRECT_IMAGE_SIZE,"tray image height should between " + TRAY_IMAGE_DIMENSION_MIN + " and " + TRAY_IMAGE_DIMENSION_MAX + " pixels, current tray image height is " + bitmap.getHeight() + ", tray image file: " + stickerPack.trayImageFile);
            }
            if (bitmap.getWidth() > TRAY_IMAGE_DIMENSION_MAX || bitmap.getWidth() < TRAY_IMAGE_DIMENSION_MIN) {
                throw new InvalidPackException(InvalidPackException.INCORRECT_IMAGE_SIZE,"tray image width should be between " + TRAY_IMAGE_DIMENSION_MIN + " and " + TRAY_IMAGE_DIMENSION_MAX + " pixels, current tray image width is " + bitmap.getWidth() + ", tray image file: " + stickerPack.trayImageFile);
            }
        } catch (IOException e) {
            String trayFileName = stickerPack.trayImageFile.replace("_SSP_",File.separator);
            trayFileName = trayFileName.replace("._.",File.separator);
            throw new InvalidPackException(InvalidPackException.FILE_NOT_FOUND,"Cannot open tray image, " + trayFileName);
        }
        final List<Sticker> stickers = stickerPack.getStickers();
        if (stickers.size() < STICKER_SIZE_MIN || stickers.size() > STICKER_SIZE_MAX) {
            throw new InvalidPackException(InvalidPackException.OUTSIDE_ALLOWABLE_RANGE,"sticker pack sticker count should be between 3 to 30 inclusive, it currently has " + stickers.size() + ", sticker pack identifier:" + stickerPack.identifier);
        }
        for (int i = 0; i < stickers.size(); i++) {
            validateSticker(context, stickerPack.identifier, stickers.get(i), i);
        }
    }

    private static void validateSticker(@NonNull Context context, @NonNull final String identifier, @NonNull final Sticker sticker, final int stickerIndex) throws InvalidPackException {
        if (sticker.emojis.size() > EMOJI_MAX_LIMIT) {
            throw new InvalidPackException(InvalidPackException.TOO_MANY_EMOJIS,"emoji count exceed limit, sticker pack identifier:" + identifier + ", filename:" + sticker.imageFileName);
        }
        if (sticker.emojis.size() < EMOJI_MIN_LIMIT) {
            throw new InvalidPackException(InvalidPackException.TOO_MANY_EMOJIS,"To provide best user experience, please associate at least 1 emoji to this sticker, sticker pack identifier:" + identifier + ", filename:" + sticker.imageFileName);
        }
        if (TextUtils.isEmpty(sticker.imageFileName)) {
            throw new InvalidPackException(InvalidPackException.EMPTY_STRING,"no file path for sticker, sticker pack identifier:" + identifier);
        }
        validateStickerFile(context, identifier, sticker.imageFileName);
        if (sticker.hasSound()) {
            validateStickerSound(context, identifier, sticker.soundFileName, StickerContentProvider.soundAlias(stickerIndex, sticker.soundFileName));
        }
    }

    /**
     * Checks a sticker's optional sound the way WhatsApp does when it imports the pack. If any sound in a pack fails
     * these checks WhatsApp rejects the whole pack, so it is better to fail here with a clear message.
     * Ported from the official WhatsApp sticker sample app (December 2026).
     */
    private static void validateStickerSound(@NonNull Context context, @NonNull final String identifier, @NonNull final String soundFileName, @NonNull final String soundAlias) throws InvalidPackException {
        final String lowerName = soundFileName.toLowerCase();
        final boolean isOpus = lowerName.endsWith(SOUND_OPUS_EXTENSION);
        final boolean isM4a = lowerName.endsWith(SOUND_M4A_EXTENSION);
        final String readableName = soundFileName.replace("_SSP_", File.separator).replace("._.", File.separator);
        if (!isOpus && !isM4a) {
            throw new InvalidPackException(InvalidPackException.INVALID_SOUND, "sticker sound should be a .opus (Ogg Opus) or .m4a (AAC) file, sticker pack identifier:" + identifier + ", sound file:" + readableName);
        }
        final byte[] soundBytes;
        try {
            soundBytes = StickerPackLoader.fetchStickerAsset(identifier, soundFileName, context);
        } catch (IOException | RuntimeException e) {
            throw new InvalidPackException(InvalidPackException.FILE_NOT_FOUND, "cannot open sticker sound file, sticker pack identifier:" + identifier + ", sound file:" + readableName);
        }
        if (soundBytes.length == 0) {
            throw new InvalidPackException(InvalidPackException.INVALID_SOUND, "sticker sound file is empty, sticker pack identifier:" + identifier + ", sound file:" + readableName);
        }
        if (soundBytes.length > SOUND_FILE_SIZE_MAX_BYTES) {
            throw new InvalidPackException(InvalidPackException.INVALID_SOUND, "sticker sound should be at most " + SOUND_FILE_SIZE_MAX_BYTES + " bytes, current file is " + soundBytes.length + " bytes, sticker pack identifier:" + identifier + ", sound file:" + readableName);
        }
        final long durationMs;
        if (isOpus) {
            if (!isOggOpus(soundBytes)) {
                throw new InvalidPackException(InvalidPackException.INVALID_SOUND, "a .opus sticker sound should be Opus audio in an Ogg container, sticker pack identifier:" + identifier + ", sound file:" + readableName);
            }
            durationMs = oggOpusDurationMs(soundBytes);
        } else {
            if (!isMp4(soundBytes)) {
                throw new InvalidPackException(InvalidPackException.INVALID_SOUND, "a .m4a sticker sound should be AAC audio in an MP4 container, sticker pack identifier:" + identifier + ", sound file:" + readableName);
            }
            if (mp4HasEditList(soundBytes)) {
                throw new InvalidPackException(InvalidPackException.INVALID_SOUND, "a .m4a sticker sound must not contain an edit list (with ffmpeg, add -use_editlist 0), sticker pack identifier:" + identifier + ", sound file:" + readableName);
            }
            durationMs = mediaDurationMs(context, identifier, soundAlias);
        }
        if (durationMs <= 0) {
            throw new InvalidPackException(InvalidPackException.INVALID_SOUND, "cannot read the duration of the sticker sound, sticker pack identifier:" + identifier + ", sound file:" + readableName);
        }
        if (durationMs > SOUND_DURATION_MAX_MS) {
            throw new InvalidPackException(InvalidPackException.INVALID_SOUND, "sticker sound max duration is " + SOUND_DURATION_MAX_MS + " ms, current duration is " + durationMs + " ms, sticker pack identifier:" + identifier + ", sound file:" + readableName);
        }
    }

    private static boolean isOggOpus(@NonNull final byte[] bytes) {
        // An Ogg Opus file starts with an Ogg page ("OggS") whose packet is the Opus identification header ("OpusHead").
        return bytes.length >= 47 && startsWith(bytes, 0, "OggS") && startsWith(bytes, 28, "OpusHead");
    }

    private static boolean isMp4(@NonNull final byte[] bytes) {
        // An MP4 (M4A) file starts with an "ftyp" box.
        return bytes.length >= 12 && startsWith(bytes, 4, "ftyp");
    }

    /**
     * Whether any track of the MP4 file has an edit list box (moov/trak/edts). WhatsApp can't measure the duration
     * of an M4A with an edit list, so it rejects the pack.
     */
    private static boolean mp4HasEditList(@NonNull final byte[] bytes) {
        final int[] moov = findBox(bytes, 0, bytes.length, "moov");
        if (moov == null) {
            return false;
        }
        int offset = moov[0];
        while (offset < moov[1]) {
            final int[] trak = findBox(bytes, offset, moov[1], "trak");
            if (trak == null) {
                return false;
            }
            if (findBox(bytes, trak[0], trak[1], "edts") != null) {
                return true;
            }
            offset = trak[1];
        }
        return false;
    }

    /**
     * Finds the first box of the given type among the boxes in bytes[start, end). Returns the start and end of its
     * payload, or null if there is none or a box doesn't fit.
     */
    @Nullable
    private static int[] findBox(@NonNull final byte[] bytes, final int start, final int end, @NonNull final String type) {
        int offset = start;
        while (offset + 8 <= end) {
            long size = readUInt32(bytes, offset);
            int headerSize = 8;
            if (size == 1) {
                if (offset + 16 > end) {
                    return null;
                }
                size = (readUInt32(bytes, offset + 8) << 32) | readUInt32(bytes, offset + 12);
                headerSize = 16;
            } else if (size == 0) {
                size = end - offset;
            }
            if (size < headerSize || offset + size > end) {
                return null;
            }
            if (startsWith(bytes, offset + 4, type)) {
                return new int[]{offset + headerSize, (int) (offset + size)};
            }
            offset += (int) size;
        }
        return null;
    }

    private static long readUInt32(@NonNull final byte[] bytes, final int offset) {
        return ((bytes[offset] & 0xFFL) << 24) | ((bytes[offset + 1] & 0xFFL) << 16) | ((bytes[offset + 2] & 0xFFL) << 8) | (bytes[offset + 3] & 0xFFL);
    }

    private static boolean startsWith(@NonNull final byte[] bytes, final int offset, @NonNull final String ascii) {
        if (bytes.length < offset + ascii.length()) {
            return false;
        }
        for (int i = 0; i < ascii.length(); i++) {
            if (bytes[offset + i] != (byte) ascii.charAt(i)) {
                return false;
            }
        }
        return true;
    }

    /**
     * The duration of an Ogg Opus file: the granule position of its last page, less the pre-skip in its OpusHead,
     * at Opus's 48 kHz. Returns -1 if it cannot be read.
     */
    private static long oggOpusDurationMs(@NonNull final byte[] bytes) {
        final int preSkip = (bytes[38] & 0xFF) | ((bytes[39] & 0xFF) << 8);
        for (int i = bytes.length - 27; i >= 0; i--) {
            if (startsWith(bytes, i, "OggS")) {
                long granulePosition = 0;
                for (int b = 7; b >= 0; b--) {
                    granulePosition = (granulePosition << 8) | (bytes[i + 6 + b] & 0xFF);
                }
                if (granulePosition <= preSkip) {
                    return -1;
                }
                return (granulePosition - preSkip) * 1000 / OPUS_SAMPLE_RATE;
            }
        }
        return -1;
    }

    private static long mediaDurationMs(@NonNull Context context, @NonNull final String identifier, @NonNull final String soundAlias) {
        final MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, StickerPackLoader.getStickerAssetUri(context, identifier, soundAlias));
            final String duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            return duration == null ? -1 : Long.parseLong(duration);
        } catch (RuntimeException e) {
            Log.e("StickerPackValidator", "cannot read sound duration, sound file: " + soundAlias, e);
            return -1;
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {
                // release() declares IOException on newer SDKs; there is nothing left to clean up.
            }
        }
    }

    private static void validateStickerFile(@NonNull Context context, @NonNull String identifier, @NonNull final String fileName) throws InvalidPackException {
        try {
            final byte[] bytes = StickerPackLoader.fetchStickerAsset(identifier, fileName, context);
            if (bytes.length > STICKER_FILE_SIZE_LIMIT_KB * ONE_KIBIBYTE) {
                throw new InvalidPackException(InvalidPackException.IMAGE_TOO_BIG,"sticker should be less than " + STICKER_FILE_SIZE_LIMIT_KB + "KB, sticker pack identifier:" + identifier + ", filename:" + fileName);
            }
            /*try {
                Bitmap webPImage = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (webPImage.getHeight() != IMAGE_HEIGHT) {
                    throw new InvalidPackException(InvalidPackException.INCORRECT_IMAGE_SIZE,"sticker height should be " + IMAGE_HEIGHT + ", sticker pack identifier:" + identifier + ", filename:" + fileName);
                }
                if (webPImage.getWidth() != IMAGE_WIDTH) {
                    throw new InvalidPackException(InvalidPackException.INCORRECT_IMAGE_SIZE,"sticker width should be " + IMAGE_WIDTH + ", sticker pack identifier:" + identifier + ", filename:" + fileName);
                }
//                if (webPImage.getFrameCount() > 1) {
//                    throw new InvalidPackException(InvalidPackException.ANIMATED_IMAGES_NOT_SUPPORTED,"sticker should be a static image, no animated sticker support at the moment, sticker pack identifier:" + identifier + ", filename:" + fileName);
//                }
            } catch (IllegalArgumentException e) {
                throw new InvalidPackException(InvalidPackException.UNSUPPORTED_IMAGE_FORMAT,"Error parsing webp image, sticker pack identifier:" + identifier + ", filename:" + fileName);
            }*/
        } catch (IOException e) {
            String stickerFileName = fileName.replace("_SSP_",File.separator);
            stickerFileName = stickerFileName.replace("._.", File.separator);

            throw new InvalidPackException(InvalidPackException.FILE_NOT_FOUND,"cannot open sticker file: sticker pack identifier:" + identifier + ", filename:" + stickerFileName+"\n\n"+e.getMessage());
        }
    }

    private static void checkStringValidity(@NonNull String string) throws InvalidPackException  {
        String pattern = "[\\w-.,'\\s]+"; // [a-zA-Z0-9_-.' ]
        if (!string.matches(pattern)) {
            throw new InvalidPackException(InvalidPackException.OTHER,string + " contains invalid characters, allowed characters are a to z, A to Z, _ , ' - . and space character");
        }
        if (string.contains("..")) {
            throw new InvalidPackException(InvalidPackException.OTHER,string + " cannot contain ..");
        }
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean isValidWebsiteUrl(String websiteUrl) throws InvalidPackException {
        try {
            new URL(websiteUrl);
        } catch (MalformedURLException e) {
            throw new InvalidPackException(InvalidPackException.INVALID_URL,"url: " + websiteUrl + " is malformed");
        }
        return URLUtil.isHttpUrl(websiteUrl) || URLUtil.isHttpsUrl(websiteUrl);

    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean isURLInCorrectDomain(String urlString, String domain) throws InvalidPackException {
        try {
            URL url = new URL(urlString);
            if (domain.equals(url.getHost())) {
                return true;
            }
        } catch (MalformedURLException e) {
            throw new InvalidPackException(InvalidPackException.INVALID_URL,"url: " + urlString + " is malformed");
        }
        return false;
    }
}
