package im.hoho.alipaybeautify;

/** Shared ordering, display palette and allowlist for the bundled themes. */
enum Station {
    SAKURA("anime_sakura", "樱色始发站", "临街站台 · 晴", 0xffa44368, 0xfff1d6d6),
    OCEAN("anime_ocean", "海风列车", "沿海支线 · 微风", 0xff286581, 0xffcadfe9),
    VIOLET("anime_violet", "紫夜天文台", "山顶观测站 · 入夜", 0xff6b5398, 0xffddd4ec),
    SILVER("anime_silver", "银月山径", "山间步道 · 月出", 0xff526380, 0xffdae1ea),
    SUNSET("anime_sunset", "落日屋顶", "旧城街区 · 黄昏", 0xff99583a, 0xfff6d8bb),
    MINT("anime_mint", "薄荷温室", "玻璃花房 · 清晨", 0xff387567, 0xffcfe5d7);

    private static final Station[] ALL = values();
    final String id, title, place;
    final int accent, tint;

    Station(String id, String title, String place, int accent, int tint) {
        this.id = id;
        this.title = title;
        this.place = place;
        this.accent = accent;
        this.tint = tint;
    }

    static Station find(String id) {
        for (Station station : ALL) if (station.id.equals(id)) return station;
        return null;
    }

    String preview(int scene) {
        String root = "themes/" + id + "/";
        switch (scene) {
            case 1: return root + "home_navi_bg";
            case 2: return root + "me_navi_bg";
            case 3: return root + "ltp/logo";
            default: return "covers/" + id + ".png";
        }
    }
}
