package co.uk.silvania.roads.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import co.uk.silvania.roads.FlenixRoads;
import co.uk.silvania.roads.blocks.GrassKerbBlock;
import co.uk.silvania.roads.blocks.HeightBlock;
import co.uk.silvania.roads.blocks.PaintBlock;
import co.uk.silvania.roads.blocks.RoadBlock;
import co.uk.silvania.roads.blocks.SidewalkBlock;
import co.uk.silvania.roads.items.HeightBlockItem;
import co.uk.silvania.roads.items.PaintBlockItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Replaces RoadBlockRenderingHandler, NonRoadBlockRenderingHandler, GrassKerbRenderingHandler,
 * GrassRoadRenderingHandler and RoadPaintRenderingHandler.
 *
 * The top of the block is a quad whose four corners rise towards higher neighbours of the same family
 * (smooth slopes), the paint block above a road is drawn on that surface, and sidewalks / grass kerbs
 * get the 45-tile connected kerb overlay.
 */
public class SurfaceModel implements BakedModel {

    /** Corner heights of the top (relative to the block's base), paint texture above, kerb overlay index. */
    /** look : 0..15, variante de texture (look & 7 : 0..7, si le pack Qualité « Réaliste » en fournit). */
    public record Surface(float nw, float sw, float se, float ne, @Nullable String paint, int kerb, int look) {
        Surface(float nw, float sw, float se, float ne, @Nullable String paint, int kerb) {
            this(nw, sw, se, ne, paint, kerb, 0);
        }

        static Surface flat(float a) {
            return new Surface(a, a, a, a, null, 0);
        }

        Surface withLook(int look) {
            return new Surface(nw, sw, se, ne, paint, kerb, look);
        }
    }

    /** Tirage stable par position : chaque bloc garde la même allure, mais ses voisins diffèrent. */
    static int look(BlockPos pos) {
        int single = (int) (mix(pos.asLong()) & 15);
        // Motif d'usure sur 5x5 blocs (fissures, faïençage, rapiéçage) : grille fixe du monde, ~30 % des carrés.
        int cx = Math.floorDiv(pos.getX(), PATCH), cz = Math.floorDiv(pos.getZ(), PATCH);
        long h = mix(((long) cx << 32) ^ (cz & 0xFFFFFFFFL) ^ 0x5DEECE66DL);
        int patch = 0;
        if ((h & 1023) < 307)
            patch = 1 + (int) ((h >>> 10) % PATTERNS) * PATCH * PATCH
                + Math.floorMod(pos.getX(), PATCH) * PATCH + Math.floorMod(pos.getZ(), PATCH);
        return single | patch << 4;
    }

    static final int PATCH = 5, PATTERNS = 4;

    static long mix(long z) {
        z *= 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 31)) * 0xBF58476D1CE4E5B9L;
        return z ^ (z >>> 29);
    }

    /** Variante d'un seul bloc dans 25 % des cas (rv1..4), sinon la texture normale. */
    static int singleVariant(int look) {
        int l = look & 15;
        return l >= 12 ? l - 11 : 0;
    }

    /** Tuile du motif 5x5 (crackP_X_Z), ou null. */
    @Nullable
    static String patchTile(int look) {
        int p = look >>> 4;
        if (p == 0)
            return null;
        p--;
        int t = p % (PATCH * PATCH);
        return "crack" + p / (PATCH * PATCH) + "_" + t / PATCH + "_" + t % PATCH;
    }

    /** Variante « __rvN » de la texture si elle existe dans l'atlas, sinon la texture normale. */
    static TextureAtlasSprite variant(String name, int n) {
        if (n > 0) {
            TextureAtlasSprite v = sprite(name + "__rv" + n);
            if (!v.contents().name().equals(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation()))
                return v;
        }
        return sprite(name);
    }

    /** UV du dessus tournées de rot quarts de tour. */
    static float[][] rotUv(float[][] uv, int rot) {
        float[][] r = new float[uv.length][];
        for (int i = 0; i < uv.length; i++)
            r[i] = uv[(i + rot) % uv.length];
        return r;
    }

    private record Key(BlockState state, Surface surface) {}

    private static final class Quads {
        final List<BakedQuad> general = new ArrayList<>();
        @SuppressWarnings("unchecked")
        final List<BakedQuad>[] culled = new List[6];
        final List<BakedQuad> all = new ArrayList<>();

        Quads() {
            for (int i = 0; i < 6; i++)
                culled[i] = new ArrayList<>();
        }

        void add(@Nullable Direction cull, BakedQuad q) {
            (cull == null ? general : culled[cull.get3DDataValue()]).add(q);
            all.add(q);
        }
    }

    private static final Map<Key, Quads> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, BakedModel> ITEM_CACHE = new ConcurrentHashMap<>();

    public static void clearCaches() {
        CACHE.clear();
        ITEM_CACHE.clear();
    }

    private final HeightBlock block;

    public SurfaceModel(HeightBlock block) {
        this.block = block;
    }

    //------------------------------------------------------------------------------
    //   World data: slopes, paint, kerb connections
    //------------------------------------------------------------------------------

    static boolean sameFamily(HeightBlock self, BlockState other) {
        return other.getBlock() instanceof HeightBlock hb && hb.family == self.family;
    }

    /** Surface height of the neighbour column at (dx, dz), relative to this block's base; NaN if none. */
    static float neighbourHeight(HeightBlock self, BlockGetter level, BlockPos pos, int dx, int dz) {
        BlockPos side = pos.offset(dx, 0, dz);
        BlockState at = level.getBlockState(side);
        BlockState up = level.getBlockState(side.above());
        if (sameFamily(self, up) && !at.isAir())
            return 1f + HeightBlock.height(up);
        if (sameFamily(self, at))
            return HeightBlock.height(at);
        return Float.NaN;
    }

    static float corner(float a, float s1, float s2, float diag) {
        boolean b1 = s1 > a, b2 = s2 > a, bd = diag > a;
        if (b1 && b2)
            return Math.max(Math.max(s1, s2), bd ? diag : a);
        if (b1)
            return s1;
        if (b2)
            return s2;
        if (bd)
            return diag;
        return a;
    }

    public static Surface computeSurface(BlockGetter level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof HeightBlock self))
            return Surface.flat(1f);
        float a = HeightBlock.height(state);
        int kerb = 0;
        if (self instanceof SidewalkBlock || self instanceof GrassKerbBlock)
            kerb = kerbIndex(self, level, pos);
        // A block covered by another surface block (or a full block) is buried: it no longer slopes,
        // otherwise its raised top / sides would run through the block above (double texture, dark faces).
        if (isCovered(level, pos))
            return new Surface(a, a, a, a, null, kerb);
        float n =neighbourHeight(self, level, pos, 0, -1);
        float ne = neighbourHeight(self, level, pos, 1, -1);
        float e = neighbourHeight(self, level, pos, 1, 0);
        float se = neighbourHeight(self, level, pos, 1, 1);
        float s = neighbourHeight(self, level, pos, 0, 1);
        float sw = neighbourHeight(self, level, pos, -1, 1);
        float w = neighbourHeight(self, level, pos, -1, 0);
        float nw = neighbourHeight(self, level, pos, -1, -1);
        // NaN > a is false, so missing neighbours never raise a corner.
        float cNE = corner(a, n, e, ne);
        float cNW = corner(a, n, w, nw);
        float cSE = corner(a, s, e, se);
        float cSW = corner(a, s, w, sw);

        String paint = null;
        if (self instanceof RoadBlock) {
            BlockState above = level.getBlockState(pos.above());
            if (above.getBlock() instanceof PaintBlock pb)
                paint = pb.textureName(pb.textureIndex(level, pos.above(), above));
        }
        return new Surface(cNW, cSW, cSE, cNE, paint, kerb);
    }

    /** True when the block above hides this one's top: another surface block or a full block. */
    static boolean isCovered(BlockGetter level, BlockPos pos) {
        BlockPos up = pos.above();
        BlockState above = level.getBlockState(up);
        if (above.isAir() || above.getBlock() instanceof PaintBlock)
            return false;
        return above.getBlock() instanceof HeightBlock || above.isCollisionShapeFullBlock(level, up);
    }

    static boolean kerbConnects(Block self, BlockGetter level, BlockPos p) {
        Block ct = level.getBlockState(p).getBlock();
        if (level.getBlockState(p.above()).getBlock() == self || level.getBlockState(p.below()).getBlock() == self)
            return true;
        if (self instanceof GrassKerbBlock && ct == Blocks.GRASS_BLOCK)
            return true;
        return ct == self;
    }

    /** NonRoadBlockCT / GrassKerb getConnectedBlockTexture (side 1). */
    static int kerbIndex(Block self, BlockGetter level, BlockPos pos) {
        boolean D = kerbConnects(self, level, pos.offset(-1, 0, 0));
        boolean U = kerbConnects(self, level, pos.offset(1, 0, 0));
        boolean L = kerbConnects(self, level, pos.offset(0, 0, -1));
        boolean R = kerbConnects(self, level, pos.offset(0, 0, 1));
        boolean LU = kerbConnects(self, level, pos.offset(1, 0, -1));
        boolean RU = kerbConnects(self, level, pos.offset(1, 0, 1));
        boolean LD = kerbConnects(self, level, pos.offset(-1, 0, -1));
        boolean RD = kerbConnects(self, level, pos.offset(-1, 0, 1));

        if (U && D && L && R && LU && LD && RU && RD) return 15;
        if (U && !D && L && R && !LU && !RU) return 32;
        if (U && D && L && !R && !LU && !LD) return 31;
        if (!U && D && L && R && !LD && !RD) return 30;
        if (U && D && !L && R && !RU && !RD) return 29;
        if (U && !D && !L && R && !RU) return 44;
        if (U && !D && L && !R && !LU) return 43;
        if (!U && D && L && !R && !LD) return 42;
        if (!U && D && !L && R && !RD) return 41;
        if (U && !D && L && R && !LU) return 40;
        if (U && D && L && !R && !LD) return 39;
        if (!U && D && L && R && !RD) return 38;
        if (U && D && !L && R && !RU) return 37;
        if (U && !D && L && R && !RU) return 36;
        if (U && D && L && !R && !LU) return 35;
        if (!U && D && L && R && !LD) return 34;
        if (U && D && !L && R && !RD) return 33;
        if (U && D && L && R) {
            if (!LU && !LD && !RU && !RD) return 28;
            if (LU && !LD && !RU && !RD) return 27;
            if (!LU && LD && !RU && !RD) return 26;
            if (!LU && !LD && !RU && RD) return 25;
            if (!LU && !LD && RU && !RD) return 24;
            if (!LU && !LD && RU && RD) return 23;
            if (LU && !LD && RU && !RD) return 22;
            if (!LU && LD && !RU && RD) return 20;
            if (!LU && LD && RU && RD) return 19;
            if (LU && !LD && RU && RD) return 18;
            if (LU && LD && RU && !RD) return 17;
            if (LU && LD && !RU && RD) return 16;
            if (LU && LD && RU && RD) return 15;
        }
        if (U && D && !L && R) return 14;
        if (U && D && L && !R) return 13;
        if (U && !D && L && R) return 12;
        if (!U && D && L && R) return 11;
        if (U && !D && !L && R) return 10;
        if (U && !D && L && !R) return 9;
        if (!U && D && !L && R) return 8;
        if (!U && D && L && !R) return 7;
        if (U && D && !L && !R) return 6;
        if (!U && !D && L && R) return 5;
        if (!U && !D && L && !R) return 4;
        if (!U && !D && !L && R) return 3;
        if (!U && D && !L && !R) return 2;
        if (U && !D && !L && !R) return 1;
        if (!U && !D && !L && !R) return 0;
        return 15;
    }

    //------------------------------------------------------------------------------
    //   Quad building
    //------------------------------------------------------------------------------

    static TextureAtlasSprite sprite(String name) {
        ResourceLocation rl = name.contains(":") ? new ResourceLocation(name)
            : new ResourceLocation(FlenixRoads.MODID, "block/" + name);
        return Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS).getSprite(rl);
    }

    static BakedQuad quad(Direction face, TextureAtlasSprite sp, int tint, float[][] p, float[][] uv) {
        Vector3f d1 = new Vector3f(p[2][0] - p[0][0], p[2][1] - p[0][1], p[2][2] - p[0][2]);
        Vector3f d2 = new Vector3f(p[3][0] - p[1][0], p[3][1] - p[1][1], p[3][2] - p[1][2]);
        Vector3f nrm = d1.cross(d2);
        if (nrm.lengthSquared() > 0)
            nrm.normalize();
        int packedNormal = ((int) (nrm.x * 127) & 255) | (((int) (nrm.y * 127) & 255) << 8)
            | (((int) (nrm.z * 127) & 255) << 16);
        int[] data = new int[32];
        for (int i = 0; i < 4; i++) {
            int o = i * 8;
            data[o] = Float.floatToRawIntBits(p[i][0]);
            data[o + 1] = Float.floatToRawIntBits(p[i][1]);
            data[o + 2] = Float.floatToRawIntBits(p[i][2]);
            data[o + 3] = -1;
            data[o + 4] = Float.floatToRawIntBits(sp.getU(uv[i][0] * 16));
            data[o + 5] = Float.floatToRawIntBits(sp.getV(uv[i][1] * 16));
            data[o + 6] = 0;
            data[o + 7] = packedNormal;
        }
        return new BakedQuad(data, tint, face, sp, true);
    }

    /** Top UVs of the old renderer: rotated 180 degrees (u = 1 - x, v = 1 - z). */
    static final float[][] UV_TOP_ROT = {{1, 1}, {1, 0}, {0, 0}, {0, 1}};
    /** Paint UVs: u = x, v = z. */
    static final float[][] UV_TOP = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
    /** Side UVs of the old renderer (texture stretched over the side, upside down). */
    static final float[][] UV_SIDE = {{1, 1}, {1, 0}, {0, 0}, {0, 1}};

    static float[][] topVerts(Surface s, float lift) {
        return new float[][] {
            {0, s.nw() + lift, 0}, {0, s.sw() + lift, 1}, {1, s.se() + lift, 1}, {1, s.ne() + lift, 0}};
    }

    /** Side quad in vanilla vertex order, top edge from corner heights hA (first vertex) and hB (last). */
    static float[][] sideVerts(Direction d, Surface s, float out) {
        return switch (d) {
            case NORTH -> new float[][] {{1, s.ne(), -out}, {1, 0, -out}, {0, 0, -out}, {0, s.nw(), -out}};
            case EAST -> new float[][] {{1 + out, s.se(), 1}, {1 + out, 0, 1}, {1 + out, 0, 0}, {1 + out, s.ne(), 0}};
            case SOUTH -> new float[][] {{0, s.sw(), 1 + out}, {0, 0, 1 + out}, {1, 0, 1 + out}, {1, s.se(), 1 + out}};
            default -> new float[][] {{-out, s.nw(), 0}, {-out, 0, 0}, {-out, 0, 1}, {-out, s.sw(), 1}};
        };
    }

    static final float[][] BOTTOM = {{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}};

    /** Upright UVs cropped to the side's height (for the grass road). */
    static float[][] uprightCropped(float[][] v) {
        float[][] uv = new float[4][];
        uv[0] = new float[] {0, 0};
        uv[1] = new float[] {0, Math.min(1, v[0][1])};
        uv[2] = new float[] {1, Math.min(1, v[3][1])};
        uv[3] = new float[] {1, 0};
        return uv;
    }

    static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    static final float OVER = 0.001f;

    static boolean flatFull(Surface s) {
        return s.nw() == 1f && s.sw() == 1f && s.se() == 1f && s.ne() == 1f;
    }

    /** A side rising above the block (slope towards a higher column) must not be culled by a full neighbour. */
    static Direction sideCull(Direction d, Surface s) {
        float[][] v = sideVerts(d, s, 0);
        return v[0][1] <= 1f && v[3][1] <= 1f ? d : null;
    }

    static Quads build(HeightBlock block, Surface s) {
        Quads q = new Quads();
        Direction topCull = flatFull(s) ? Direction.UP : null;
        float[][] top = topVerts(s, 0);
        // Pas de rotation : les variantes partagent leurs bords et se raccordent seulement dans le même sens.
        int vn = singleVariant(s.look());
        float[][] uvTop = UV_TOP_ROT;

        if (block instanceof RoadBlock road) {
            if (road.style == RoadBlock.Style.GRASS) {
                TextureAtlasSprite grass = sprite("minecraft:block/grass_block_top");
                TextureAtlasSprite dirt = sprite("minecraft:block/dirt");
                TextureAtlasSprite overlay = sprite("minecraft:block/grass_block_side_overlay");
                q.add(topCull, quad(Direction.UP, grass, 0, top, UV_TOP_ROT));
                for (Direction d : SIDES) {
                    float[][] v = sideVerts(d, s, 0);
                    float[][] uv = uprightCropped(v);
                    q.add(sideCull(d, s), quad(d, dirt, -1, v, uv));
                    q.add(sideCull(d, s), quad(d, overlay, 0, v, uv));
                }
                q.add(Direction.DOWN, quad(Direction.DOWN, dirt, -1, BOTTOM, UV_SIDE));
            } else {
                TextureAtlasSprite sp = variant(road.texture, vn);
                TextureAtlasSprite side = variant(road.sideTexture, vn);
                boolean upright = road.style == RoadBlock.Style.VANILLA;
                q.add(topCull, quad(Direction.UP, sp, -1, top, upright ? UV_TOP_ROT : uvTop));
                for (Direction d : SIDES) {
                    // Vanilla textures are drawn upright, cropped from their top like vanilla slabs.
                    float[][] v = sideVerts(d, s, 0);
                    q.add(sideCull(d, s), quad(d, side, -1, v, upright ? uprightCropped(v) : UV_SIDE));
                }
                q.add(Direction.DOWN, quad(Direction.DOWN, sprite(road.bottomTexture), -1, BOTTOM, UV_SIDE));
                String tile = upright ? null : patchTile(s.look());
                if (tile != null)
                    q.add(topCull, quad(Direction.UP, sprite(tile), -1, topVerts(s, OVER / 2), UV_TOP));
            }
            if (s.paint() != null)
                q.add(null, quad(Direction.UP, sprite(s.paint()), -1, topVerts(s, OVER), UV_TOP));
        } else if (block instanceof SidewalkBlock walk) {
            TextureAtlasSprite base = variant(walk.texture, vn);
            TextureAtlasSprite sideOverlay = sprite("kerboverlay_14");
            q.add(topCull, quad(Direction.UP, base, -1, top, uvTop));
            q.add(topCull, quad(Direction.UP, sprite("kerboverlay_" + s.kerb()), -1, topVerts(s, OVER), UV_TOP_ROT));
            for (Direction d : SIDES) {
                q.add(sideCull(d, s), quad(d, base, -1, sideVerts(d, s, 0), UV_SIDE));
                q.add(sideCull(d, s), quad(d, sideOverlay, -1, sideVerts(d, s, OVER), UV_SIDE));
            }
            q.add(Direction.DOWN, quad(Direction.DOWN, base, -1, BOTTOM, UV_SIDE));
        } else {
            TextureAtlasSprite grass = sprite("minecraft:block/grass_block_top");
            TextureAtlasSprite dirt = sprite("minecraft:block/dirt");
            TextureAtlasSprite sideOverlay = sprite("kerboverlay_14");
            q.add(topCull, quad(Direction.UP, grass, 0, top, UV_TOP_ROT));
            q.add(topCull, quad(Direction.UP, sprite("kerboverlay_" + s.kerb()), -1, topVerts(s, OVER), UV_TOP_ROT));
            for (Direction d : SIDES) {
                q.add(sideCull(d, s), quad(d, dirt, -1, sideVerts(d, s, 0), UV_SIDE));
                q.add(sideCull(d, s), quad(d, sideOverlay, -1, sideVerts(d, s, OVER), UV_SIDE));
            }
            q.add(Direction.DOWN, quad(Direction.DOWN, dirt, -1, BOTTOM, UV_SIDE));
        }
        return q;
    }

    //------------------------------------------------------------------------------
    //   BakedModel
    //------------------------------------------------------------------------------

    /** Surface of the block at pos in the world (slopes, paint, kerb, texture variant). */
    public static Surface worldSurface(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return computeSurface(level, pos, state).withLook(look(pos));
    }

    /** Quads for one face (side == null: unculled quads) of a block with the given surface; cached. */
    public List<BakedQuad> quads(@Nullable BlockState state, @Nullable Direction side, @Nullable Surface s) {
        if (state == null)
            return Collections.emptyList();
        Surface surface = s != null ? s : Surface.flat(HeightBlock.height(state));
        Quads q = CACHE.computeIfAbsent(new Key(state, surface), k -> build(block, surface));
        return side == null ? q.general : q.culled[side.get3DDataValue()];
    }

    /** Without world data (vanilla path): flat top at the block's own height. */
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
        return quads(state, side, null);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return true;
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        if (block instanceof RoadBlock road)
            return sprite(road.style == RoadBlock.Style.GRASS ? "minecraft:block/dirt" : road.texture);
        if (block instanceof SidewalkBlock walk)
            return sprite(walk.texture);
        return sprite("minecraft:block/dirt");
    }

    static ItemTransform tr(float rx, float ry, float rz, float tx, float ty, float tz, float sc) {
        return new ItemTransform(new Vector3f(rx, ry, rz), new Vector3f(tx / 16f, ty / 16f, tz / 16f),
            new Vector3f(sc, sc, sc));
    }

    public static final ItemTransforms BLOCK_TRANSFORMS = new ItemTransforms(
        tr(75, 45, 0, 0, 2.5f, 0, 0.375f),
        tr(75, 45, 0, 0, 2.5f, 0, 0.375f),
        tr(0, 225, 0, 0, 0, 0, 0.4f),
        tr(0, 45, 0, 0, 0, 0, 0.4f),
        tr(0, 0, 0, 0, 0, 0, 1f),
        tr(30, 225, 0, 0, 0, 0, 0.625f),
        tr(0, 0, 0, 0, 3, 0, 0.25f),
        tr(0, 0, 0, 0, 0, 0, 0.5f));

    @Override
    public ItemTransforms getTransforms() {
        return BLOCK_TRANSFORMS;
    }

    @Override
    public ItemOverrides getOverrides() {
        return overrides;
    }

    private TextureAtlasSprite particle() {
        return getParticleIcon();
    }

    private final ItemOverrides overrides = new ItemOverrides() {
        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level,
            @Nullable LivingEntity entity, int seed)
        {
            int h = HeightBlockItem.heightOf(stack);
            return ITEM_CACHE.computeIfAbsent(block.getClass().getName() + "|" + block.getDescriptionId() + "|" + h,
                k -> new ItemModel(build(block, Surface.flat((h + 1) / 16f)).all, SurfaceModel.this::particle));
        }
    };

    //------------------------------------------------------------------------------
    //   Items
    //------------------------------------------------------------------------------

    /** Inventory model of paint items: half-height tarmac with the paint on top (RoadPaintRenderingHandler). */
    public static class PaintItemModel extends ItemModel {
        private final PaintBlock paint;

        public PaintItemModel(PaintBlock paint) {
            super(Collections.emptyList(), () -> sprite(paint.textureName(0)));
            this.paint = paint;
        }

        @Override
        public ItemOverrides getOverrides() {
            return paintOverrides;
        }

        private final ItemOverrides paintOverrides = new ItemOverrides() {
            @Override
            public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level,
                @Nullable LivingEntity entity, int seed)
            {
                int meta = PaintBlockItem.baseMeta(stack);
                return ITEM_CACHE.computeIfAbsent(paint.getDescriptionId() + "|" + meta, k -> {
                    HeightBlock base = FlenixRoads.ROADS.get("road_block_base1").get();
                    Surface s = new Surface(0.5f, 0.5f, 0.5f, 0.5f, paint.textureName(paint.itemTexture(meta)), 0);
                    return new ItemModel(build(base, s).all, () -> sprite(paint.textureName(0)));
                });
            }
        };
    }

    public static class ItemModel implements BakedModel {
        private final List<BakedQuad> quads;
        private final java.util.function.Supplier<TextureAtlasSprite> particle;

        public ItemModel(List<BakedQuad> quads, java.util.function.Supplier<TextureAtlasSprite> particle) {
            this.quads = quads;
            this.particle = particle;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
            return side == null ? quads : Collections.emptyList();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return true;
        }

        @Override
        public boolean isGui3d() {
            return true;
        }

        @Override
        public boolean usesBlockLight() {
            return true;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return particle.get();
        }

        @Override
        public ItemTransforms getTransforms() {
            return BLOCK_TRANSFORMS;
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }

        // Forge : surcharge IForgeBakedModel (même résultat que RenderTypeHelper pour du cutout) ; ignoré sous Fabric.
        @SuppressWarnings("unused")
        public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
            return List.of(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
        }
    }
}
