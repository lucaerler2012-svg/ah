package de.vaultauto;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.Set;

/**
 * Schaust du einen aktiven Vault an und im "Loch" wird ein Heavy Core (oder Mace) angezeigt,
 * wird der passende Key automatisch eingelöst.
 */
public class VaultAutoClient implements ClientModInitializer {

    // Items, bei denen automatisch eingelöst werden soll
    private static final Set<Item> WANTED = Set.of(Items.HEAVY_CORE, Items.MACE);

    private int cooldown = 0;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        if (cooldown > 0) { cooldown--; return; }
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.screen != null) return;
        if (!(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) return;

        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        if (!(state.getBlock() instanceof VaultBlock)) return;
        if (state.getValue(BlockStateProperties.VAULT_STATE) != VaultState.ACTIVE) return;

        BlockEntity be = mc.level.getBlockEntity(hit.getBlockPos());
        if (!(be instanceof VaultBlockEntity vault)) return;

        // Das Item, das im Vault "im Loch" angezeigt wird
        ItemStack display = vault.getSharedData().getDisplayItem();
        if (display.isEmpty() || !WANTED.contains(display.getItem())) return;

        // Ominous Vault -> Ominous Trial Key, sonst normaler Trial Key
        boolean ominous = state.getValue(BlockStateProperties.OMINOUS);
        Item key = ominous ? Items.OMINOUS_TRIAL_KEY : Items.TRIAL_KEY;
        if (!selectKey(mc, key)) return;

        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
        mc.player.swing(InteractionHand.MAIN_HAND);
        cooldown = 20; // 1 Sekunde Pause
    }

    private boolean selectKey(Minecraft mc, Item key) {
        Inventory inv = mc.player.getInventory();
        if (inv.getItem(inv.getSelectedSlot()).is(key)) return true;
        for (int i = 0; i < 9; i++) {
            if (inv.getItem(i).is(key)) {
                inv.setSelectedSlot(i);
                return true;
            }
        }
        return false;
    }
}
