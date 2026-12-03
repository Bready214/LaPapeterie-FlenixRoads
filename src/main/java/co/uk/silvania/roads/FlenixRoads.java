package co.uk.silvania.roads;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import co.uk.silvania.roads.blocks.GrassKerbBlock;
import co.uk.silvania.roads.blocks.PaintBlock;
import co.uk.silvania.roads.blocks.RoadBlock;
import co.uk.silvania.roads.blocks.SidewalkBlock;
import co.uk.silvania.roads.blocks.VanillaSurfaces;
import co.uk.silvania.roads.network.FRNetwork;
import co.uk.silvania.roads.client.ClientSetup;
import co.uk.silvania.roads.items.HeightBlockItem;
import co.uk.silvania.roads.items.PaintBlockItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(FlenixRoads.MODID)
public class FlenixRoads {

    public static final String MODID = "flenixroads";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    /** Road surfaces (paint can be placed on these). */
    public static final Map<String, RegistryObject<RoadBlock>> ROADS = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<SidewalkBlock>> SIDEWALKS = new LinkedHashMap<>();
    public static final List<RegistryObject<Block>> STREET_BLOCKS = new ArrayList<>();
    public static final Map<String, RegistryObject<PaintBlock>> PAINTS = new LinkedHashMap<>();
    /** Minecraft blocks as road surfaces (see VanillaSurfaces). */
    public static final Map<String, RegistryObject<RoadBlock>> MC_SURFACES = new LinkedHashMap<>();
    public static RegistryObject<GrassKerbBlock> SIDEWALK_GRASS;

    public static RegistryObject<Item> PNEUMATIC_DRILL, TARMAC_CUTTER, IMPACT_WRENCH, TARMAC_FRAGMENTS;

    static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5f, 6f)
            .requiresCorrectToolForDrops().sound(SoundType.STONE);
    }

    static <B extends Block> RegistryObject<B> block(String name, Supplier<B> sup, boolean heightItem) {
        RegistryObject<B> ro = BLOCKS.register(name, sup);
        ITEMS.register(name, () -> heightItem ? new HeightBlockItem(ro.get(), new Item.Properties())
            : new BlockItem(ro.get(), new Item.Properties()));
        return ro;
    }

    static void road(String name, String texture, boolean tarmac) {
        ROADS.put(name, block(name, () -> new RoadBlock(stone(), RoadBlock.Style.TEXTURED, texture, tarmac), true));
    }

    static void vanillaRoad(String name, String texture, RoadBlock.Style style, BlockBehaviour.Properties props) {
        ROADS.put(name, block(name, () -> new RoadBlock(props, style, texture, false), true));
    }

    static String mcTexture(String id, String tex, String top) {
        if (tex.equals("=top"))
            return top;
        return "minecraft:block/" + tex;
    }

    static void mcSurface(String entry) {
        String[] f = entry.trim().split("\\s+");
        String id = f[0];
        String top = mcTexture(id, f.length > 2 ? f[2] : id, null);
        String side = f.length > 3 ? mcTexture(id, f[3], top) : top;
        String bottom = f.length > 4 ? mcTexture(id, f[4], top) : top;
        String name = "mc_" + id;
        MC_SURFACES.put(name, block(name, () -> {
            Block src = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
            if (src == null || src == Blocks.AIR)
                throw new IllegalStateException("Unknown vanilla block " + id);
            return new RoadBlock(BlockBehaviour.Properties.copy(src), RoadBlock.Style.VANILLA, top, side, bottom, false,
                src);
        }, true));
    }

    static void paint(String name, PaintBlock.Kind kind, String texture) {
        RegistryObject<PaintBlock> ro = BLOCKS.register(name, () -> new PaintBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.2f).noCollission()
                .noOcclusion().sound(SoundType.STONE), kind, texture));
        ITEMS.register(name, () -> new PaintBlockItem(ro.get(), new Item.Properties()));
        PAINTS.put(name, ro);
    }

    static {
        // --- Roads (FRBlocks.roadBlocks) ---
        road("road_block_base1", "roadblockbase1", true);
        road("road_block_concrete", "roadblockconcrete", false);
        road("road_block_concrete2", "roadblockconcrete2", false);
        road("road_block_light", "roadblocklight", true);
        road("road_block_fine", "roadblockfine", true);
        road("road_block_dark", "roadblockdark", true);
        road("road_block_pale", "roadblockpale", true);
        road("road_block_red", "roadblockred", true);
        road("road_block_blue", "roadblockblue", true);
        road("road_block_white", "roadblockwhite", true);
        road("road_block_yellow", "roadblockyellow", true);
        road("road_block_green", "roadblockgreen", true);
        road("road_block_muddy", "roadblockmuddy", false);
        road("road_block_muddy_dried", "roadblockmuddydried", false);
        vanillaRoad("road_block_stone", "minecraft:block/stone", RoadBlock.Style.VANILLA, stone());
        vanillaRoad("road_block_grass", "minecraft:block/grass_block_top", RoadBlock.Style.GRASS,
            BlockBehaviour.Properties.of().mapColor(MapColor.GRASS).strength(0.6f).sound(SoundType.GRASS));
        vanillaRoad("road_block_dirt", "minecraft:block/dirt", RoadBlock.Style.VANILLA,
            BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.5f).sound(SoundType.GRAVEL));
        vanillaRoad("road_block_gravel", "minecraft:block/gravel", RoadBlock.Style.VANILLA,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(0.6f).sound(SoundType.GRAVEL));
        vanillaRoad("road_block_sand", "minecraft:block/sand", RoadBlock.Style.VANILLA,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.5f).sound(SoundType.SAND));

        // --- Minecraft blocks as surfaces ---
        for (String e : VanillaSurfaces.ENTRIES) {
            if (e.contains("#COLOR#"))
                for (String c : VanillaSurfaces.COLORS)
                    mcSurface(e.replace("#COLOR#", c));
            else
                mcSurface(e);
        }

        // --- Sidewalks ---
        SIDEWALK_GRASS = block("sidewalk_grass", () -> new GrassKerbBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.GRASS).strength(1.5f).sound(SoundType.GRASS)), true);
        for (int i = 1; i <= 4; i++) {
            final String tex = "sidewalk" + i;
            SIDEWALKS.put(tex, block(tex, () -> new SidewalkBlock(stone(), tex), true));
        }
        for (int i = 0; i < 16; i++)
            STREET_BLOCKS.add(block("street_block_" + i, () -> new Block(stone()), false));

        // --- Paints ---
        paint("line_block1", PaintBlock.Kind.LINE, "lineblock1");
        paint("line_block2", PaintBlock.Kind.LINE, "lineblock2");
        paint("line_block3", PaintBlock.Kind.LINE, "lineblock3");
        paint("line_block4", PaintBlock.Kind.LINE, "lineblock4");
        paint("double_line_block1", PaintBlock.Kind.LINE, "doublelineblock1");
        paint("double_line_block2", PaintBlock.Kind.LINE, "doublelineblock2");
        paint("icon_block1", PaintBlock.Kind.ICON, "iconblock1");
        paint("icon_block2", PaintBlock.Kind.ICON, "iconblock2");
        paint("icon_block3", PaintBlock.Kind.WIDE, "iconblock3");
        for (String s : new String[] {"2345", "6789", "abcd", "efgh", "ijkl", "mnop", "qrst", "uvwx", "yz01", "misc"})
            paint("icon_letters_" + s, PaintBlock.Kind.ICON, "iconletters" + s);

        // --- Tools (FRItems) ---
        PNEUMATIC_DRILL = ITEMS.register("pneumatic_drill", () -> new Item(new Item.Properties().stacksTo(1)));
        TARMAC_CUTTER = ITEMS.register("tarmac_cutter", () -> new Item(new Item.Properties().stacksTo(1)));
        IMPACT_WRENCH = ITEMS.register("impact_wrench", () -> new Item(new Item.Properties().stacksTo(1)));
        TARMAC_FRAGMENTS = ITEMS.register("tarmac_fragments", () -> new Item(new Item.Properties()));
    }

    static void heights(CreativeModeTab.Output out, Block b) {
        for (int h = 0; h < 16; h++)
            out.accept(HeightBlockItem.stackFor(b, h));
    }

    public static final RegistryObject<CreativeModeTab> TAB_ROADS = TABS.register("roads", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.flenixroads.roads"))
        .icon(() -> HeightBlockItem.stackFor(ROADS.get("road_block_base1").get(), 11))
        .displayItems((p, out) -> ROADS.values().forEach(r -> heights(out, r.get())))
        .build());

    public static final RegistryObject<CreativeModeTab> TAB_MC = TABS.register("minecraft", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.flenixroads.minecraft"))
        .icon(() -> HeightBlockItem.stackFor(MC_SURFACES.get("mc_stone_bricks").get(), 7))
        .displayItems((p, out) -> MC_SURFACES.values().forEach(r -> out.accept(HeightBlockItem.stackFor(r.get(), 15))))
        .build());

    public static final RegistryObject<CreativeModeTab> TAB_PAINTS = TABS.register("paints", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.flenixroads.paints"))
        .icon(() -> PaintBlockItem.stackFor(PAINTS.get("line_block1").get(), 0))
        .displayItems((p, out) -> PAINTS.values().forEach(r -> {
            for (int base : r.get().kind.creativeMetas())
                out.accept(PaintBlockItem.stackFor(r.get(), base));
        }))
        .build());

    public static final RegistryObject<CreativeModeTab> TAB_SIDEWALKS = TABS.register("sidewalks", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.flenixroads.sidewalks"))
        .icon(() -> HeightBlockItem.stackFor(SIDEWALKS.get("sidewalk1").get(), 15))
        .displayItems((p, out) -> {
            heights(out, SIDEWALK_GRASS.get());
            SIDEWALKS.values().forEach(r -> heights(out, r.get()));
            STREET_BLOCKS.forEach(r -> out.accept(r.get()));
        })
        .build());

    public static final RegistryObject<CreativeModeTab> TAB_TOOLS = TABS.register("tools", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.flenixroads.tools"))
        .icon(() -> new ItemStack(PNEUMATIC_DRILL.get()))
        .displayItems((p, out) -> {
            out.accept(PNEUMATIC_DRILL.get());
            out.accept(TARMAC_CUTTER.get());
            out.accept(IMPACT_WRENCH.get());
            out.accept(TARMAC_FRAGMENTS.get());
        })
        .build());

    public FlenixRoads() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        FRNetwork.register();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSetup.init(bus));
    }
}
