package com.example.sportmate;

/**
 * Konfigurasi Cloudinary untuk upload foto / video chat.
 *
 * Cara mengisi:
 * 1. Daftar gratis di https://cloudinary.com (tanpa kartu kredit).
 * 2. Buka Dashboard, salin "Cloud name" ke CLOUD_NAME di bawah.
 * 3. Buka Settings > Upload > Upload presets > Add upload preset.
 *    - Preset name: sportmate_unsigned (atau nama lain)
 *    - Signing Mode: Unsigned
 *    - Save
 * 4. Samakan UPLOAD_PRESET dengan nama preset tersebut.
 */
public final class CloudinaryConfig {

    // Contoh: "dxxxxxxx" (lihat di Cloudinary Dashboard)
    public static final String CLOUD_NAME = "gvpu08wt";

    // Nama upload preset yang dibuat dengan Signing Mode = Unsigned
    public static final String UPLOAD_PRESET = "sportmate_unsigned";

    public static boolean isConfigured() {
        return CLOUD_NAME != null
                && !CLOUD_NAME.trim().isEmpty()
                && !CLOUD_NAME.startsWith("ISI_")
                && UPLOAD_PRESET != null
                && !UPLOAD_PRESET.trim().isEmpty();
    }

    private CloudinaryConfig() { }
}
