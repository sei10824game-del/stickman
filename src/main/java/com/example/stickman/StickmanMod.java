package com.example.stickman;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

@Mod(StickmanMod.ID)
public class StickmanMod {
    public static final String ID = "stickman";
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    public static final RegistryObject<CreativeModeTab> TAB_ORIGINAL = tab("original", false);
    public static final RegistryObject<CreativeModeTab> TAB_EXISTING = tab("existing", true);
    public static final Map<StickmanType, RegistryObject<EntityType<StickmanEntity>>> TYPES = new java.util.LinkedHashMap<>();
    public static final Map<StickmanType, RegistryObject<Item>> EGGS = new java.util.LinkedHashMap<>();

    private static RegistryObject<CreativeModeTab> tab(String name, boolean existing) {
        return TABS.register(name, () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.stickman." + name))
                .icon(() -> new ItemStack(EGGS.get(java.util.Arrays.stream(StickmanType.values()).filter(k -> k.existing() == existing).findFirst().orElse(StickmanType.values()[0])).get()))
                .displayItems((params, out) -> EGGS.forEach((k, i) -> { if (k.existing() == existing) out.accept(i.get()); }))
                .build());
    }

    static {
        for (StickmanType k : StickmanType.values()) {
            RegistryObject<EntityType<StickmanEntity>> t = ENTITIES.register(k.id, () ->
                    EntityType.Builder.<StickmanEntity>of((et, l) -> new StickmanEntity(et, l, k), MobCategory.MONSTER)
                            .sized((float) (0.5 * k.scale), (float) (1.8 * k.scale)).clientTrackingRange(10).build(ID + ":" + k.id));
            TYPES.put(k, t);
            EGGS.put(k, ITEMS.register(k.id + "_spawn_egg", () ->
                    new ForgeSpawnEggItem(t, k.color, 0xFFFFFF, new Item.Properties())));
        }
    }

    public StickmanMod() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        bus.register(ModEvents.class);
    }

    public static class ModEvents {
        @SubscribeEvent
        public static void attributes(EntityAttributeCreationEvent e) {
            TYPES.forEach((k, t) -> e.put(t.get(), StickmanEntity.attributes(k).build()));
        }

        @SubscribeEvent
        public static void spawns(SpawnPlacementRegisterEvent e) {
            TYPES.values().forEach(t -> e.register(t.get(), SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                    SpawnPlacementRegisterEvent.Operation.OR));
        }

    }

    @Mod.EventBusSubscriber(modid = ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientEvents {
        static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(ID, "stickman"), "main");
        static final ResourceLocation TEX = new ResourceLocation(ID, "textures/entity/stickman.png");

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
            e.registerLayerDefinition(LAYER, StickmanModel::create);
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            TYPES.values().forEach(t -> e.registerEntityRenderer(t.get(), Renderer::new));
        }

        static class Renderer extends MobRenderer<StickmanEntity, StickmanModel> {
            Renderer(EntityRendererProvider.Context c) { super(c, new StickmanModel(c.bakeLayer(LAYER)), 0.3F); }
            private static final java.util.Map<String, ResourceLocation> SKINS = new java.util.HashMap<>();
            /** textures/entity/skins/<id>.png replaces the procedural look entirely (TEX = none). */
            private static ResourceLocation skin(String id) {
                return SKINS.computeIfAbsent(id, i -> {
                    ResourceLocation l = new ResourceLocation(ID, "textures/entity/skins/" + i + ".png");
                    return net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(l).isPresent() ? l : TEX;
                });
            }
            @Override public void render(StickmanEntity e, float yaw, float pt, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource b, int light) {
                getModel().skinned = skin(e.kind.id) != TEX;
                super.render(e, yaw, pt, ps, b, light);
            }
            @Override public ResourceLocation getTextureLocation(StickmanEntity e) { return skin(e.kind.id); }
            @Override protected void scale(StickmanEntity e, PoseStack ps, float pt) {
                float s = (float) e.kind.scale * 0.9F; // model is 32px (2 blocks) tall -> 1.8
                ps.scale(s, s, s);
            }
        }
    }
}
