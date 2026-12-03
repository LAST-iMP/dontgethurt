package com.lastimp.dgh.neoforge.event.eventBus;

import com.lastimp.dgh.common.utils.command.Command;
import com.lastimp.dgh.common.entry.register.ModVillagers;
import com.lastimp.dgh.common.event.eventHandler.LivingEntityEventHandler;
import com.lastimp.dgh.common.event.eventHandler.PlayerEventHandler;
import com.lastimp.dgh.common.event.eventHandler.VillagerEventHandler;
import com.lastimp.dgh.common.utils.Utils;
import com.lastimp.dgh.compact.organBridge.OrganSurgeryPlan;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

@EventBusSubscriber(modid = Utils.MODID)
public class GameEventBus {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        Command.onRegisterCommands(event.getDispatcher());
    }

    @SubscribeEvent
    public static void addCustomTrades(VillagerTradesEvent event) {
        ModVillagers.addCustomTrades(event.getType(), event.getTrades());
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof LivingEntity livingEntity)) return;
        LivingEntityEventHandler.addOrgan(livingEntity);
    }

    @SubscribeEvent
    public static void logIn(PlayerEvent.PlayerLoggedInEvent event) {
        PlayerEventHandler.logIn(event.getEntity());
    }

    @SubscribeEvent
    public static void logOut(PlayerEvent.PlayerLoggedOutEvent event) {
        PlayerEventHandler.logOut(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerInteractEntity(PlayerInteractEvent.EntityInteract event) {
        var result = PlayerEventHandler.onPlayerInteractEntity(event.getEntity(), event.getTarget(), event.getHand());
        if (result.consumesAction()) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        PlayerEventHandler.onPlayerRespawn(event.getEntity());
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        var entity = event.getEntity();
        if (!(entity instanceof LivingEntity livingEntity)) return;
        LivingEntityEventHandler.tickPre(livingEntity);
    }

    @SubscribeEvent
    public static void onBreath(LivingBreatheEvent event) {
        if (event.canBreathe())
            event.setCanBreathe(LivingEntityEventHandler.onBreath(event.getEntity()));
    }

    @SubscribeEvent
    public static void onInjury(LivingDamageEvent.Pre event) {
        var damage = LivingEntityEventHandler.onInjury(event.getEntity(), event.getSource(), event.getNewDamage());
        event.setNewDamage(damage);
    }

    @SubscribeEvent
    public static void onHealing(LivingHealEvent event) {
        LivingEntityEventHandler.onHealing(event.getEntity(), event.getAmount());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntityEventHandler.onLivingDeath(event.getEntity());
    }
    /** 实体被移出世界时立即中止，包括切换维度、移除玩家等路径。 */
    @SubscribeEvent
    public static void abortOrganSurgeryOnLeave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) OrganSurgeryPlan.abortAndRefund(player);
    }

    /** 在正常停服保存玩家数据之前，将输入归还普通库存。 */
    @SubscribeEvent
    public static void abortOrganSurgeryOnStop(ServerStoppingEvent event) {
        for (var player : event.getServer().getPlayerList().getPlayers()) {
            OrganSurgeryPlan.abortAndRefund(player);
        }
    }
}
