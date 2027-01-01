package os.student.focus.theme

private fun theme(
    id: String,
    name: String,
    dark: Boolean,
    bg: Int,
    surface: Int,
    variant: Int,
    text: Int,
    secondary: Int,
    accent: Int,
    divider: Int,
    dock: Int,
    drawer: Int,
    card: Int,
    folder: Int,
    overlay: Int,
    search: Int,
    widget: Int,
    nav: Int,
    mono: Boolean = false,
) = ThemeSpec(
    id = id,
    name = name,
    builtIn = true,
    dark = dark,
    background = bg,
    surface = surface,
    surfaceVariant = variant,
    primaryText = text,
    secondaryText = secondary,
    accent = accent,
    divider = divider,
    dock = dock,
    drawer = drawer,
    card = card,
    folder = folder,
    iconTint = if (mono) accent else 0,
    monochromeIcons = mono,
    overlay = overlay,
    searchBar = search,
    widget = widget,
    navBar = nav,
)

object BuiltInThemes {
    val all: List<ThemeSpec> = listOf(
        theme("matte-graphite", "Matte Graphite", true, 0xFF1A1C1E.toInt(), 0xFF242628.toInt(), 0xFF2E3134.toInt(), 0xFFE6E4E1.toInt(), 0xFFA8A6A2.toInt(), 0xFFB8B4AE.toInt(), 0xFF3A3D40.toInt(), 0xFF202224.toInt(), 0xFF16181A.toInt(), 0xFF2A2C2F.toInt(), 0xFF323538.toInt(), 0xFF121416.toInt(), 0xFF2C2E31.toInt(), 0xFF26282B.toInt(), 0xFF141618.toInt()),
        theme("amoled-black", "AMOLED Black", true, 0xFF000000.toInt(), 0xFF0A0A0A.toInt(), 0xFF141414.toInt(), 0xFFF2F2F2.toInt(), 0xFF9A9A9A.toInt(), 0xFFC8C8C8.toInt(), 0xFF222222.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF101010.toInt(), 0xFF161616.toInt(), 0xFF000000.toInt(), 0xFF121212.toInt(), 0xFF0E0E0E.toInt(), 0xFF000000.toInt()),
        theme("soft-light", "Soft Light", false, 0xFFF4F1EB.toInt(), 0xFFFBF9F5.toInt(), 0xFFE7E2DA.toInt(), 0xFF2C2A28.toInt(), 0xFF6E6A64.toInt(), 0xFF8A8175.toInt(), 0xFFDDD8D0.toInt(), 0xFFEFEBE4.toInt(), 0xFFF7F4EF.toInt(), 0xFFFFFFFF.toInt(), 0xFFE8E3DA.toInt(), 0xFFE7E2DA.toInt(), 0xFFEFEBE4.toInt(), 0xFFFBF9F5.toInt(), 0xFFF4F1EB.toInt()),
        theme("matte-sage", "Matte Sage", false, 0xFFE7EBE4.toInt(), 0xFFF3F5F0.toInt(), 0xFFD5DDD4.toInt(), 0xFF243028.toInt(), 0xFF5E6B62.toInt(), 0xFF6E8B74.toInt(), 0xFFC9D2C8.toInt(), 0xFFDDE3D8.toInt(), 0xFFEEF2EA.toInt(), 0xFFF7F8F4.toInt(), 0xFFD5DDD2.toInt(), 0xFFD5DDD4.toInt(), 0xFFE3E8DE.toInt(), 0xFFF3F5F0.toInt(), 0xFFE7EBE4.toInt()),
        theme("midnight-blue", "Midnight Blue", true, 0xFF121820.toInt(), 0xFF1A2330.toInt(), 0xFF243140.toInt(), 0xFFE4E8EE.toInt(), 0xFF9AA6B5.toInt(), 0xFF8EA0B8.toInt(), 0xFF2C3A4C.toInt(), 0xFF10161E.toInt(), 0xFF0E141C.toInt(), 0xFF1E2836.toInt(), 0xFF283648.toInt(), 0xFF0C1218.toInt(), 0xFF1C2634.toInt(), 0xFF1A2330.toInt(), 0xFF10161E.toInt()),
        theme("warm-sand", "Warm Sand", false, 0xFFEFE6D6.toInt(), 0xFFF7F1E6.toInt(), 0xFFE4D7C3.toInt(), 0xFF3A3126.toInt(), 0xFF7A6E5E.toInt(), 0xFFA68462.toInt(), 0xFFD9CBB6.toInt(), 0xFFE7DCC8.toInt(), 0xFFF3EBDD.toInt(), 0xFFFBF6EE.toInt(), 0xFFE6D8C4.toInt(), 0xFFE4D7C3.toInt(), 0xFFEADFCE.toInt(), 0xFFF7F1E6.toInt(), 0xFFEFE6D6.toInt()),
        theme("monochrome", "Monochrome", true, 0xFF111111.toInt(), 0xFF1C1C1C.toInt(), 0xFF2A2A2A.toInt(), 0xFFFFFFFF.toInt(), 0xFFBDBDBD.toInt(), 0xFFFFFFFF.toInt(), 0xFF333333.toInt(), 0xFF0E0E0E.toInt(), 0xFF161616.toInt(), 0xFF222222.toInt(), 0xFF2E2E2E.toInt(), 0xFF000000.toInt(), 0xFF242424.toInt(), 0xFF1A1A1A.toInt(), 0xFF111111.toInt(), mono = true),
        theme("grayscale", "Grayscale", true, 0xFF2B2B2B.toInt(), 0xFF353535.toInt(), 0xFF404040.toInt(), 0xFFECECEC.toInt(), 0xFFB0B0B0.toInt(), 0xFFD0D0D0.toInt(), 0xFF4A4A4A.toInt(), 0xFF262626.toInt(), 0xFF303030.toInt(), 0xFF3A3A3A.toInt(), 0xFF454545.toInt(), 0xFF222222.toInt(), 0xFF383838.toInt(), 0xFF333333.toInt(), 0xFF2B2B2B.toInt(), mono = true),
        theme("matte-lavender", "Matte Lavender", true, 0xFF1E1C24.toInt(), 0xFF282633.toInt(), 0xFF332F40.toInt(), 0xFFECE8F2.toInt(), 0xFFB3A9C2.toInt(), 0xFFA394B8.toInt(), 0xFF3C3850.toInt(), 0xFF1A1820.toInt(), 0xFF17151C.toInt(), 0xFF2C2938.toInt(), 0xFF3A3550.toInt(), 0xFF141218.toInt(), 0xFF2A2734.toInt(), 0xFF262433.toInt(), 0xFF1A1820.toInt()),
        theme("forest-slate", "Forest Slate", true, 0xFF141A17.toInt(), 0xFF1C2420.toInt(), 0xFF26302B.toInt(), 0xFFE4EAE6.toInt(), 0xFFA3B0A8.toInt(), 0xFF8FA396.toInt(), 0xFF303A35.toInt(), 0xFF121815.toInt(), 0xFF101614.toInt(), 0xFF222A26.toInt(), 0xFF2C3832.toInt(), 0xFF0E1411.toInt(), 0xFF1E2622.toInt(), 0xFF1C2420.toInt(), 0xFF121815.toInt()),
    )

    fun byId(id: String): ThemeSpec? = all.firstOrNull { it.id == id }
}
