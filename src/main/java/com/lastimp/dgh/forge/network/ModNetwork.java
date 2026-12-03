
package com.lastimp.dgh.forge.network;

import com.lastimp.dgh.common.network.message.*;
import com.lastimp.dgh.common.utils.ResourceHelper;
import com.lastimp.dgh.forge.network.handler.ClientPayloadHandler;
import com.lastimp.dgh.forge.network.handler.ServerPayloadHandler;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class ModNetwork {
    public static SimpleChannel SERVER_INSTANCE;
    public static SimpleChannel CLIENT_INSTANCE;
    private static int ID = 0;

    public static int nextID() {
        return ID++;
    }

    public static void registerMessage() {
        SERVER_INSTANCE = NetworkRegistry.newSimpleChannel(
                ResourceHelper.ModResource("server_networking"),
                () -> "1.0",
                (s) -> true,
                (s) -> true
        );

        CLIENT_INSTANCE = NetworkRegistry.newSimpleChannel(
                ResourceHelper.ModResource("client_networking"),
                () -> "2.0",
                (s) -> true,
                (s) -> true
        );

        CLIENT_INSTANCE.registerMessage(
                nextID(),
                MyReadAllConditionData.class,
                MyReadAllConditionData::toBytes,
                MyReadAllConditionData::new,
                ClientPayloadHandler::handleReadAllConditionData,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CLIENT_INSTANCE.registerMessage(
                nextID(),
                MyServerConfigSynData.class,
                MyServerConfigSynData::toBytes,
                MyServerConfigSynData::new,
                ClientPayloadHandler::handleServerConfigSYNData,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        SERVER_INSTANCE.registerMessage(
                nextID(),
                MyReadAllConditionData.class,
                MyReadAllConditionData::toBytes,
                MyReadAllConditionData::new,
                ServerPayloadHandler::handleReadAllConditionData,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        SERVER_INSTANCE.registerMessage(
                nextID(),
                MyKeyPressedData.class,
                MyKeyPressedData::toBytes,
                MyKeyPressedData::new,
                ServerPayloadHandler::handleClientPress,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        SERVER_INSTANCE.registerMessage(
                nextID(),
                MyHealingItemUseData.class,
                MyHealingItemUseData::toBytes,
                MyHealingItemUseData::new,
                ServerPayloadHandler::handleHealingItemUsageData,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        CLIENT_INSTANCE.registerMessage(
                nextID(),
                OrganPageData.class,
                OrganPageData::toBytes,
                OrganPageData::read,
                ClientPayloadHandler::handleOrganPage,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }
}
