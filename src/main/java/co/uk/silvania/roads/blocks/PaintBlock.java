package co.uk.silvania.roads.blocks;

import java.util.List;

import co.uk.silvania.roads.items.PaintBlockItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * LineBlock / IconBlock / IconBlockWide. Sits in the block above a road; it is invisible itself and
 * drawn by the road below (client.SurfaceModel) on the road's (possibly sloped) surface.
 * META keeps the old metadata: base variant + placement rotation.
 */
public class PaintBlock extends Block {

    public static final IntegerProperty META = IntegerProperty.create("meta", 0, 15);

    public enum Kind {
        LINE(17, 0, 2), ICON(16, 0, 4, 8, 12), WIDE(48, 0, 4, 8, 12);

        public final int textureCount;
        private final int[] creative;

        Kind(int textureCount, int... creative) {
            this.textureCount = textureCount;
            this.creative = creative;
        }

        public int[] creativeMetas() {
            return creative;
        }

        /** Creative/item variant a placed meta came from. */
        public int baseOf(int meta) {
            if (this == LINE)
                return meta <= 1 ? 0 : 2;
            return meta & ~3;
        }
    }

    public final Kind kind;
    public final String texture;

    private static final VoxelShape[] SHAPES = new VoxelShape[17];
    static {
        for (int h = 1; h <= 16; h++)
            SHAPES[h] = Block.box(0, h - 16 + 0.16, 0, 16, h - 16 + 0.6, 16);
    }

    public PaintBlock(Properties props, Kind kind, String texture) {
        super(props);
        this.kind = kind;
        this.texture = texture;
        registerDefaultState(stateDefinition.any().setValue(META, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(META);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        BlockState below = level.getBlockState(pos.below());
        int h = below.getBlock() instanceof HeightBlock ? below.getValue(HeightBlock.HEIGHT) + 1 : 16;
        return SHAPES[h];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        int base = PaintBlockItem.baseMeta(ctx.getItemInHand());
        int direction = Mth.floor(ctx.getRotation() * 4f / 360f + 2.5) & 3;
        if (kind == Kind.LINE && base <= 1) {
            if (direction == 2)
                direction = 0;
            else if (direction == 3)
                direction = 1;
        }
        return defaultBlockState().setValue(META, Math.min(15, base + direction));
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).getBlock() instanceof RoadBlock;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos,
        BlockPos otherPos)
    {
        if (dir == Direction.DOWN && !canSurvive(state, level, pos))
            return Blocks.AIR.defaultBlockState();
        return state;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of(PaintBlockItem.stackFor(this, kind.baseOf(state.getValue(META))));
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return PaintBlockItem.stackFor(this, kind.baseOf(state.getValue(META)));
    }

    //------------------------------------------------------------------------------
    //   Texture selection (getConnectedBlockTexture of the 1.7.10 classes)
    //------------------------------------------------------------------------------

    /** Texture used for the inventory icon (getIcon(side, meta)). */
    public int itemTexture(int meta) {
        if (kind == Kind.LINE)
            return meta <= 1 ? 0 : 11;
        return meta;
    }

    public String textureName(int index) {
        if (index < 0 || index >= kind.textureCount)
            index = 0;
        return texture + "_" + index;
    }

    private boolean connects(BlockGetter level, int selfMeta, BlockPos other) {
        BlockState st = level.getBlockState(other);
        if (kind == Kind.WIDE)
            return st.getBlock() == this && st.getValue(META) == selfMeta;
        if (texture.equals("lineblock3") && st.getBlock() instanceof PaintBlock pb && pb.texture.equals("iconblock1")
            && selfMeta <= 1 && st.getValue(META) <= 7)
            return true;
        return st.getBlock() == this;
    }

    public int textureIndex(BlockGetter level, BlockPos pos, BlockState state) {
        int meta = state.getValue(META);
        return switch (kind) {
            case ICON -> meta;
            case LINE -> lineIndex(level, pos, meta);
            case WIDE -> {
                int i = wideIndex(level, pos, meta);
                yield i < kind.textureCount ? i : meta;
            }
        };
    }

    private int lineIndex(BlockGetter level, BlockPos pos, int meta) {
        boolean w = connects(level, meta, pos.west());
        boolean e = connects(level, meta, pos.east());
        boolean n = connects(level, meta, pos.north());
        boolean s = connects(level, meta, pos.south());
        if (meta != 0 && meta != 1) {
            if (meta <= 5) {
                if (meta != 2 && meta != 4) {
                    if (meta != 3 && meta != 5) {
                        if (n && w) return 14;
                        if (n && e) return 11;
                        if (s && e) return 13;
                        return 0;
                    }
                    if (n && e && s && w) return 16;
                    return meta == 3 ? 12 : 14;
                }
                if (n && e && s && w) return 15;
                return meta == 2 ? 11 : 13;
            }
            return 0;
        }
        if (n && s && w && e) return 10;
        if (n && s && w) return 8;
        if (n && s && e) return 6;
        if (n && w && e) return 9;
        if (s && w && e) return 7;
        if (s && w) return 4;
        if (s && e) return 3;
        if (n && w) return 5;
        if (n && e) return 2;
        if (n && s) return 0;
        if (w && e) return 1;
        if (meta == 0 && w) return 8;
        if (meta == 0 && e) return 6;
        if (meta == 1 && n) return 9;
        if (meta == 1 && s) return 7;
        return meta;
    }

    private int wideIndex(BlockGetter level, BlockPos pos, int meta) {
        boolean w1 = connects(level, meta, pos.west()), e1 = connects(level, meta, pos.east());
        boolean n1 = connects(level, meta, pos.north()), s1 = connects(level, meta, pos.south());
        boolean west2 = w1 && connects(level, meta, pos.west(2));
        boolean east2 = e1 && connects(level, meta, pos.east(2));
        boolean north2 = n1 && connects(level, meta, pos.north(2));
        boolean south2 = s1 && connects(level, meta, pos.south(2));
        boolean west = w1 && !west2, east = e1 && !east2, north = n1 && !north2, south = s1 && !south2;
        boolean eastWest = w1 && e1, northSouth = n1 && s1;
        boolean iN = meta % 4 == 0, iE = meta % 4 == 1, iS = meta % 4 == 2, iW = meta % 4 == 3;
        boolean lo = meta <= 3, hi = meta >= 4 && meta <= 7;

        if (eastWest && !west2 && !east2) {
            if (lo) { if (iN) return 49; if (iS) return 55; }
            if (hi) { if (iN) return 61; if (iS) return 67; }
        }
        if (west2 && !east) {
            if (lo) { if (iN) return 50; if (iS) return 54; }
            if (hi) { if (iN) return 62; if (iS) return 66; }
        }
        if (east2 && !west) {
            if (lo) { if (iN) return 48; if (iS) return 56; }
            if (hi) { if (iN) return 60; if (iS) return 68; }
        }
        if (northSouth && !north2 && !south2) {
            if (lo) { if (iE) return 52; if (iW) return 58; }
            if (hi) { if (iE) return 64; if (iW) return 70; }
        }
        if (north2 && !south) {
            if (lo) { if (iE) return 53; if (iW) return 57; }
            if (hi) { if (iE) return 65; if (iW) return 69; }
        }
        if (south2 && !north) {
            if (lo) { if (iE) return 51; if (iW) return 59; }
            if (hi) { if (iE) return 63; if (iW) return 71; }
        }
        if (!east && west) {
            if (lo) { if (iN) return 17; if (iS) return 20; }
            if (hi) { if (iN) return 25; if (iS) return 28; }
        }
        if (east && !west) {
            if (lo) { if (iN) return 16; if (iS) return 21; }
            if (hi) { if (iN) return 24; if (iS) return 29; }
        }
        if (!north && south) {
            if (lo) { if (iE) return 18; if (iW) return 23; }
            if (hi) { if (iE) return 26; if (iW) return 31; }
        }
        if (north && !south) {
            if (lo) { if (iE) return 19; if (iW) return 22; }
            if (hi) { if (iE) return 27; if (iW) return 30; }
        }
        return meta;
    }
}
