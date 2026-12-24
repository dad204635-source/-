package me.autoreplant;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class AutoReplantClient implements ClientModInitializer {

    // какой блок -> чем его сажать
    private static final Map<Block, Item> SEEDS = Map.of(
            Blocks.WHEAT, Items.WHEAT_SEEDS,
            Blocks.CARROTS, Items.CARROT,
            Blocks.POTATOES, Items.POTATO,
            Blocks.BEETROOTS, Items.BEETROOT_SEEDS,
            Blocks.NETHER_WART, Items.NETHER_WART
    );

    private static final class Task {
        final BlockPos pos;
        final Block crop;
        int age = 0;

        Task(BlockPos pos, Block crop) {
            this.pos = pos;
            this.crop = crop;
        }
    }

    private final List<Task> tasks = new ArrayList<>();

    @Override
    public void onInitializeClient() {
        Config.load();

        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            if (!Config.protect || !level.isClientSide()) return InteractionResult.PASS;
            BlockState state = level.getBlockState(pos);
            boolean young = (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state))
                    || (state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE) < 3);
            return young ? InteractionResult.FAIL : InteractionResult.PASS;
        });

        ClientPlayerBlockBreakEvents.AFTER.register((level, player, pos, state) -> {
            if (Config.replant && SEEDS.containsKey(state.getBlock())) {
                tasks.add(new Task(pos.immutable(), state.getBlock()));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.level == null || client.gameMode == null) {
            tasks.clear();
            return;
        }

        Iterator<Task> it = tasks.iterator();
        while (it.hasNext()) {
            Task task = it.next();
            task.age++;

            if (task.age < Config.delay) continue;          // даём серверу сломать блок
            if (!Config.replant || task.age > Config.delay + 40) {                 // 2 секунды и сдаёмся
                it.remove();
                continue;
            }

            if (client.screen != null) continue; // открыт инвентарь или меню
            if (!client.level.getBlockState(task.pos).isAir()) continue;

            BlockPos soil = task.pos.below();
            Block needed = task.crop == Blocks.NETHER_WART ? Blocks.SOUL_SAND : Blocks.FARMLAND;
            if (!client.level.getBlockState(soil).is(needed)) continue;

            Vec3 top = Vec3.atCenterOf(soil).add(0, 0.5, 0);
            if (player.getEyePosition().distanceTo(top) > player.blockInteractionRange()) continue;

            if (plant(client, player, soil, top, SEEDS.get(task.crop))) {
                it.remove();
                return;                          // не больше одной посадки за тик
            }
        }
    }

    private boolean plant(Minecraft client, LocalPlayer player, BlockPos soil, Vec3 top, Item seed) {
        Inventory inv = player.getInventory();
        int oldSlot = inv.getSelectedSlot();
        InteractionHand hand = InteractionHand.MAIN_HAND;

        if (player.getOffhandItem().is(seed)) {
            hand = InteractionHand.OFF_HAND;
        } else {
            int slot = -1;
            for (int i = 0; i < 9; i++) {
                if (inv.getItem(i).is(seed)) {
                    slot = i;
                    break;
                }
            }
            if (slot == -1) return false;        // семян в хотбаре нет
            inv.setSelectedSlot(slot);
        }

        BlockHitResult hit = new BlockHitResult(top, Direction.UP, soil, false);
        client.gameMode.useItemOn(player, hand, hit);
        player.swing(hand);

        if (Config.returnSlot) inv.setSelectedSlot(oldSlot);
        return true;
    }
}
