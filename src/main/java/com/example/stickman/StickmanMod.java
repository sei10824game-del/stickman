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
    static { for (String g : new String[]{"original", "existing"}) for (String r : StickmanType.ROLES) tab(g, r); }
    public static final Map<StickmanType, RegistryObject<EntityType<StickmanEntity>>> TYPES = new java.util.LinkedHashMap<>();
    public static final Map<StickmanType, RegistryObject<Item>> EGGS = new java.util.LinkedHashMap<>();

    /** one creative tab per (original|existing) x role, items in registration (= themed batch) order */
    private static void tab(String group, String role) {
        boolean existing = group.equals("existing");
        @SuppressWarnings("unchecked") java.util.List<net.minecraft.world.item.Item>[] items = new java.util.List[1];
        TABS.register(group + "_" + role, () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.stickman." + group + "_" + role))
                .icon(() -> new ItemStack(EGGS.entrySet().stream().filter(en -> en.getKey().existing() == existing && en.getKey().role().equals(role))
                        .findFirst().orElse(EGGS.entrySet().iterator().next()).getValue().get()))
                .displayItems((params, out) -> {
                    if (items[0] == null) { // ~19k eggs: filter once per tab instead of on every rebuild
                        java.util.List<net.minecraft.world.item.Item> l = new java.util.ArrayList<>();
                        for (boolean f : new boolean[]{true, false}) EGGS.forEach((k, i) -> { if (k.featured() == f && k.existing() == existing && k.role().equals(role)) l.add(i.get()); });
                        items[0] = l;
                    }
                    items[0].forEach(out::accept);
                })
                .build());
    }

    static {
        for (StickmanType k : StickmanType.values()) {
            RegistryObject<EntityType<StickmanEntity>> t = ENTITIES.register(k.id, () ->
                    EntityType.Builder.<StickmanEntity>of((et, l) -> new StickmanEntity(et, l, k), MobCategory.MONSTER)
                            .sized((float) (0.5 * k.scale), (float) (1.8 * k.scale)).clientTrackingRange(10).build(ID + ":" + k.id));
            TYPES.put(k, t);
            EGGS.put(k, ITEMS.register(k.id + "_spawn_egg", () ->
                    new ForgeSpawnEggItem(t, k.color, Appearance.of(k).accent, new Item.Properties())));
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
            // one renderer (and one baked model) shared by all types: per-type instances meant ~19k model trees
            TYPES.values().forEach(t -> e.registerEntityRenderer(t.get(), Renderer::shared));
        }

        static class Renderer extends MobRenderer<StickmanEntity, StickmanModel> {
            private static Renderer shared;
            private static EntityRendererProvider.Context sharedCtx;
            static synchronized Renderer shared(EntityRendererProvider.Context c) {
                if (shared == null || sharedCtx != c) { shared = new Renderer(c); sharedCtx = c; SKINS = null; }
                return shared;
            }
            Renderer(EntityRendererProvider.Context c) { super(c, new StickmanModel(c.bakeLayer(LAYER)), 0.3F); }
            /** ids that have a custom skin PNG; listed once per resource reload instead of probing per entity. */
            private static java.util.Set<String> SKINS;
            private static final java.util.Map<StickmanType, ResourceLocation> SKIN_LOC = new java.util.IdentityHashMap<>();
            /** textures/entity/skins/<id>.png replaces the procedural look entirely (TEX = none). */
            private static ResourceLocation skin(StickmanType k) {
                if (SKINS == null) {
                    SKIN_LOC.clear();
                    SKINS = new java.util.HashSet<>();
                    net.minecraft.client.Minecraft.getInstance().getResourceManager()
                            .listResources("textures/entity/skins", l -> l.getNamespace().equals(ID) && l.getPath().endsWith(".png"))
                            .keySet().forEach(l -> { String n = l.getPath(); SKINS.add(n.substring(n.lastIndexOf('/') + 1, n.length() - 4)); });
                }
                return SKIN_LOC.computeIfAbsent(k, t -> SKINS.contains(t.id) ? new ResourceLocation(ID, "textures/entity/skins/" + t.id + ".png") : TEX);
            }
            @Override public void render(StickmanEntity e, float yaw, float pt, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource b, int light) {
                getModel().skinned = skin(e.kind) != TEX;
                super.render(e, yaw, pt, ps, b, light);
            }
            @Override public ResourceLocation getTextureLocation(StickmanEntity e) { return skin(e.kind); }
            @Override protected void scale(StickmanEntity e, PoseStack ps, float pt) {
                float s = (float) e.kind.scale * 0.9F; // model is 32px (2 blocks) tall -> 1.8
                ps.scale(s, s, s);
            }
        }
    }
}
