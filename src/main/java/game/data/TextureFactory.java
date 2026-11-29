package game.data;

import game.interactor.gameModel.Texture;

/**
 * data access
 */
public class TextureFactory implements LoadTextureBoundary{

    @Override
    /** Placeholder resource loader. Currently returns null for every request. */
    public Texture loadTexture(String texturePath, int width, int height) {
        // load file and create a texture object
        return null;
    }
}
