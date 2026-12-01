package com.lastimp.dgh.compact.clothAPI;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.lastimp.dgh.common.utils.Utils;
import com.lastimp.dgh.neoforge.config.ConfigNF;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Optional;

@EventBusSubscriber(modid = Utils.MODID, value = Dist.CLIENT)
public final class ClothConfigScreen {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(ClothConfigScreen::init);
    }

    private static void init() {
        if (ModList.get().isLoaded("cloth_config")) {
            ModList.get().getModContainerById(Utils.MODID).ifPresent(container -> {
                    IConfigScreenFactory factory = (modContainer, parent) -> create(parent);
                    container.registerExtensionPoint(IConfigScreenFactory.class, factory);
            });
        }
    }

    public static Screen create(Screen parent) {
        ModConfigSpec spec = ConfigNF.SPEC;

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.translatable("dgh.config.dgh"));

        ConfigCategory category = builder.getOrCreateCategory(
                Component.translatable("dgh.config.general")
        );

        if (spec.isLoaded()) {
            add(builder, category, spec, spec.getValues());
            builder.setSavingRunnable(spec::save);
        } else {
            category.addEntry(
                    builder.entryBuilder()
                            .startTextDescription(Component.literal(
                                    "配置尚未加载，请进入世界后再打开。"
                            ))
                            .build()
            );
        }
        return builder.build();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void add(
            ConfigBuilder builder,
            ConfigCategory category,
            ModConfigSpec spec,
            UnmodifiableConfig config
    ) {
        for (var entry : config.valueMap().entrySet()) {
            if (entry.getValue() instanceof UnmodifiableConfig nested) {
                add(builder, category, spec, nested);
                continue;
            }

            if (!(entry.getValue() instanceof ModConfigSpec.ConfigValue value)) {
                continue;
            }

            ModConfigSpec.ValueSpec definition = (ModConfigSpec.ValueSpec) spec.getSpec().get(value.getPath());

            Object current = value.get();
            Object defaultValue = value.getDefault();

            Component label = Component.translatable("dgh.config.option." + entry.getKey());

            if (current instanceof Boolean b) {
                category.addEntry(
                        builder.entryBuilder()
                                .startBooleanToggle(label, b)
                                .setDefaultValue((Boolean) defaultValue)
                                .setSaveConsumer(value::set)
                                .build()
                );
            } else if (current instanceof Integer n) {
                category.addEntry(
                        builder.entryBuilder()
                                .startIntField(label, n)
                                .setDefaultValue((Integer) defaultValue)
                                .setErrorSupplier(v ->
                                        validate(definition, v))
                                .setSaveConsumer(value::set)
                                .build()
                );
            } else if (current instanceof Double n) {
                category.addEntry(
                        builder.entryBuilder()
                                .startDoubleField(label, n)
                                .setDefaultValue((Double) defaultValue)
                                .setErrorSupplier(v ->
                                        Double.isFinite(v)
                                                ? validate(definition, v)
                                                : invalid())
                                .setSaveConsumer(value::set)
                                .build()
                );
            }
        }
    }

    private static Optional<Component> validate(ModConfigSpec.ValueSpec definition, Object value) {
        return definition != null && definition.test(value)
                ? Optional.empty()
                : invalid();
    }

    private static Optional<Component> invalid() {
        return Optional.of(Component.translatable("dgh.config.invalid"));
    }
}
