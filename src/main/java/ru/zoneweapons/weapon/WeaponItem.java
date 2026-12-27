package ru.zoneweapons.weapon;

import net.fabricmc.fabric.api.item.v1.FabricItem;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

public class WeaponItem extends Item implements FabricItem {
    private static final String AMMO_KEY = "Ammo";

    private final WeaponSpec spec;
    private final Item ammoItem;

    public WeaponItem(WeaponSpec spec, Item ammoItem, Settings settings) {
        super(settings);
        this.spec = spec;
        this.ammoItem = ammoItem;
    }

    public WeaponSpec spec() {
        return spec;
    }

    public Item ammoItem() {
        return ammoItem;
    }

    public static int getAmmo(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt == null ? 0 : nbt.getInt(AMMO_KEY);
    }

    public static void setAmmo(ItemStack stack, int ammo) {
        stack.getOrCreateNbt().putInt(AMMO_KEY, ammo);
    }

    /** Стрельбу ведёт сервер по пакетам; обычное использование предмета отключено. */
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        return TypedActionResult.fail(user.getStackInHand(hand));
    }

    @Override
    public boolean allowNbtUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.zoneweapons.ammo", getAmmo(stack), spec.magazineSize())
                .formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.zoneweapons.controls").formatted(Formatting.DARK_GRAY));
    }
}
