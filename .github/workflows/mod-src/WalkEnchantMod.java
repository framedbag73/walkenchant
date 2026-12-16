package com.example.walkenchant;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

@Mod(WalkEnchantMod.MOD_ID)
@Mod.EventBusSubscriber(modid = WalkEnchantMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class WalkEnchantMod {

    public static final String MOD_ID = "walkenchant";

    private static final Random RANDOM = new Random();
    private static final Map<UUID, Vector3d> lastPositions = new HashMap<>();
    private static final Map<UUID, Long> lastEnchantTime = new HashMap<>();

    private static final long COOLDOWN_TICKS = 10;
    private static final int MAX_ENCHANT_LEVEL = 24000;

    public WalkEnchantMod() { }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        PlayerEntity player = event.player;
        if (player.world.isRemote) return;

        UUID id = player.getUniqueID();
        Vector3d currentPos = player.getPositionVec();
        Vector3d lastPos = lastPositions.put(id, currentPos);
        if (lastPos == null) return;

        if (currentPos.distanceTo(lastPos) < 0.005) return;

        long now = player.world.getGameTime();
        long lastTime = lastEnchantTime.getOrDefault(id, -1000L);
        if (now - lastTime < COOLDOWN_TICKS) return;
        lastEnchantTime.put(id, now);

        List<ItemStack> enchantable = new ArrayList<>();
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (!stack.isEmpty() && stack.isEnchantable()) {
                enchantable.add(stack);
            }
        }
        if (enchantable.isEmpty()) return;

        ItemStack target = enchantable.get(RANDOM.nextInt(enchantable.size()));

        List<Enchantment> candidates = new ArrayList<>();
        for (Enchantment ench : ForgeRegistries.ENCHANTMENTS) {
            if (ench.canApply(target)) {
                int lvl = EnchantmentHelper.getEnchantmentLevel(ench, target);
                if (lvl < MAX_ENCHANT_LEVEL) {
                    candidates.add(ench);
                }
            }
        }
        if (candidates.isEmpty()) return;

        Enchantment chosen = candidates.get(RANDOM.nextInt(candidates.size()));
        Map<Enchantment, Integer> existing = EnchantmentHelper.getEnchantments(target);
        existing.put(chosen, existing.getOrDefault(chosen, 0) + 1);
        EnchantmentHelper.setEnchantments(existing, target);
    }
}
