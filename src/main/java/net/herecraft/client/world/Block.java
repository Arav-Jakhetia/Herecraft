package net.herecraft.client.world;

public class Block {
    private final String id;
    private final boolean hasCollision;
    private final int topTextureLayer;
    private final int sideTextureLayer;
    private final int bottomTextureLayer;

    public Block(String id, boolean hasCollision, int textureLayer) {
        this(id, hasCollision, textureLayer, textureLayer, textureLayer);
    }

    public Block(String id, boolean hasCollision, int topTextureLayer, int sideTextureLayer, int bottomTextureLayer) {
        this.id = id;
        this.hasCollision = hasCollision;
        this.topTextureLayer = topTextureLayer;
        this.sideTextureLayer = sideTextureLayer;
        this.bottomTextureLayer = bottomTextureLayer;
    }

    public String getId() {
        return id;
    }

    public boolean hasCollision() {
        return hasCollision;
    }

    public boolean isGrass() {
        return id.equals("grass");
    }

    public boolean isDirt() {
        return id.equals("dirt");
    }

    public boolean isSapling() {
        return id.endsWith("_sapling");
    }

    public int getTopTextureLayer() {
        return topTextureLayer;
    }

    public int getSideTextureLayer() {
        return sideTextureLayer;
    }

    public int getBottomTextureLayer() {
        return bottomTextureLayer;
    }
}
