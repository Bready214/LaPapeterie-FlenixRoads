package co.uk.silvania.roads.blocks;

/** GrassKerb: grass top with the connected kerb overlay, dirt sides. Connects to grass blocks too. */
public class GrassKerbBlock extends HeightBlock {

    public GrassKerbBlock(Properties props) {
        super(props, Family.KERB);
    }
}
