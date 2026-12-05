package net.herecraft.client.world;

public final class Blocks {
    private Blocks() {}

    public static final Block AIR = new Block("air", false, 0);
    public static final Block GRASS = new Block("grass", true, 0, 1, 2);
    public static final Block DIRT = new Block("dirt", true, 2);
    public static final Block STONE = new Block("stone", true, 3);
    public static final Block COBBLESTONE = new Block("cobblestone", true, 4);
    public static final Block OAK_PLANKS = new Block("oak_planks", true, 5);
    public static final Block OAK_SAPLING = new Block("oak_sapling", false, 7);
}
