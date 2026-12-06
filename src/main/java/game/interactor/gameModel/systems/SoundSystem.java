package game.interactor.gameModel.systems;

import game.interactor.gameModel.Skin;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.systems.systemBoundaries.Collidable;
import game.interactor.outputData.RenderableData;
import game.interactor.outputData.RenderableData.SoundEvent;
import game.settings.GameSettings;

import java.util.ArrayList;
import java.util.List;

/** Keeps the sounds made in the last moment, and how loud they are to whoever listens. */
final class SoundSystem {

    private static final int EVENT_TICKS =
            (int) Math.ceil(RenderableData.SOUND_EVENT_SECONDS * GameSettings.FPS);

    /** Where a sound is made. The same coordinates are another place in a cave. */
    private record Place(double x, double y, boolean inCave) {

        double loudnessTo(Collidable listener) {
            if (inCave == listener.isCollidable()) {
                return 0;
            }
            double[] ears = listener.getLocation();
            double distance = Math.hypot(x - ears[0], y - ears[1]);
            return Math.max(0, 1 - distance / GameSettings.HEARING_DISTANCE);
        }
    }

    /** A sound made in one tick, at one or more places: it is heard once, from the nearest. */
    private static final class Noise {
        private final long number = RenderableData.nextSoundEventNumber();
        private final Sound sound;
        private final Skin skin;
        private final String file;
        private final List<Place> places = new ArrayList<>();
        private int remainingTicks = EVENT_TICKS;

        Noise(Sound sound, Skin skin) {
            this.sound = sound;
            this.skin = skin;
            this.file = sound.getFile(skin);
        }
    }

    private final List<Noise> noises = new ArrayList<>();

    /** Makes a sound where a body is, as made with a skin. */
    void play(Sound sound, Skin skin, Collidable source) {
        double[] location = source.getLocation();
        play(sound, skin, new Place(location[0], location[1], !source.isCollidable()));
    }

    /** Makes a sound at a place outside caves, as made with a skin. */
    void play(Sound sound, Skin skin, double x, double y) {
        play(sound, skin, new Place(x, y, false));
    }

    private void play(Sound sound, Skin skin, Place place) {
        for (Noise noise : noises) {
            if (noise.sound == sound && noise.skin == skin
                    && noise.remainingTicks == EVENT_TICKS) {
                noise.places.add(place);
                return;
            }
        }
        Noise noise = new Noise(sound, skin);
        noise.places.add(place);
        noises.add(noise);
    }

    void tick() {
        noises.forEach(noise -> noise.remainingTicks--);
        noises.removeIf(noise -> noise.remainingTicks <= 0);
    }

    /** Returns the sounds of the last moment that a listener can hear, oldest first. */
    List<SoundEvent> getEvents(Collidable listener) {
        List<SoundEvent> events = new ArrayList<>();
        for (Noise noise : noises) {
            double volume = noise.places.stream()
                    .mapToDouble(place -> place.loudnessTo(listener))
                    .max().orElse(0);
            if (volume > 0) {
                events.add(new SoundEvent(noise.number, noise.file, volume));
            }
        }
        return events;
    }

    void clear() {
        noises.clear();
    }
}
