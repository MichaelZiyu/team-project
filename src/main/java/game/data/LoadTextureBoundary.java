package game.data;

import game.interactor.gameModel.core.Texture;

import java.io.Serializable;

/** Resource-loading port for images with explicit drawing dimensions. */
public interface LoadTextureBoundary extends Serializable {

    /** Loads an image from texturePath with the requested drawing width and height in pixels. */
    Texture loadTexture(String texturePath, int width, int height);
}
