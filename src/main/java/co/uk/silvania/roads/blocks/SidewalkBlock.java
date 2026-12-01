package co.uk.silvania.roads.blocks;

/** NonRoadBlockCT: sidewalk texture with the connected kerb overlay on top. */
public class SidewalkBlock extends HeightBlock {

    public final String texture;

    public SidewalkBlock(Properties props, String texture) {
        super(props, Family.SIDEWALK);
        this.texture = texture;
    }
}
