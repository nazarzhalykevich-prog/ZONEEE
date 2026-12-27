package ru.zoneweapons.weapon;

/** Характеристики оружия. Новое оружие = новая константа, предмет и модель. */
public record WeaponSpec(
        int magazineSize,
        int fireIntervalTicks,
        float damage,
        double range,
        float baseSpread,
        float maxSpread,
        float spreadPerShot,
        float recoilPitch,
        float recoilYaw,
        int reloadTicks,
        int drawTicks) {

    /** 2 тика между выстрелами = 600 выстрелов в минуту. */
    public static final WeaponSpec POLOZ9 =
            new WeaponSpec(30, 2, 4.0f, 64.0, 0.8f, 4.5f, 0.35f, 1.3f, 0.6f, 50, 12);
}
