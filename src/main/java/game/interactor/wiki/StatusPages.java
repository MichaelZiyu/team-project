package game.interactor.wiki;

import static game.interactor.wiki.Units.percent;
import static game.interactor.wiki.Units.seconds;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.entityStates.StatusState;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.scene.StatusEffectScene;
import game.interactor.wiki.WikiPage.Section;
import game.interactor.wiki.WikiPage.Stat;
import game.interactor.gameModel.core.GameSettings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The wiki's pages about statuses, one for each kind seen over an entity, its picture the effect
 * shown. What a status does is read off one of its kind, and how long it lasts from the game's
 * own settings.
 */
public final class StatusPages {

    private final LoadTextureBoundary loader;

    /**
     * Makes the pages from the game's images.
     *
     * @param loader loads the statuses' effects
     */
    public StatusPages(LoadTextureBoundary loader) {
        this.loader = loader;
    }

    /** Makes a page about every kind of status seen over an entity, in the game's order. */
    public List<WikiPage> pages() {
        return Arrays.stream(StatusType.values())
                .filter(type -> type.create().getTexturePath() != null)
                .map(this::page)
                .toList();
    }

    /** Makes a kind of status's page. */
    WikiPage page(StatusType type) {
        StatusState status = type.create();
        List<Stat> stats = List.of(
                new Stat("Kind", status.isHarmful() ? "Negative" : "Positive"),
                new Stat("Usual duration", seconds(type.getDefaultTicks())),
                new Stat("Can move", yesOrNo(!status.preventsMoving())),
                new Stat("Can act", yesOrNo(!status.preventsActing())),
                new Stat("Can raise shield", yesOrNo(
                        !status.preventsShielding() && !status.preventsActing())),
                new Stat("Speed", speed(status.getSpeedBonus())),
                new Stat("HP loss", hpLoss(status.getHpLossPerTick())),
                new Stat("Damage taken", status.preventsHarm()
                        ? "None" : percent(status.getDamageShare())));
        List<Section> sections = new ArrayList<>(sections(type));
        if (status.isHarmful()) {
            sections.add(new Section("Keeping it off",
                    "Being purified takes it away and keeps it off, as a parry does for "
                            + seconds(GameSettings.PARRY_REWARD_TICKS)
                            + ". A blow blocked by a raised shield puts no status on you."));
        }
        return new WikiPage(title(type), loader.loadTexture(status.getTexturePath(),
                StatusEffectScene.WIDTH, StatusEffectScene.HEIGHT), stats, sections);
    }

    private static String title(StatusType type) {
        return switch (type) {
            case STUN -> "Stunned";
            case INVINCIBLE -> "Invincible";
            case PURIFY -> "Purified";
            case BIND -> "Bound";
            case DRAIN -> "Drained";
            case BURN -> "Burning";
            case SHOCK -> "Shocked";
            default -> type.name();
        };
    }

    private static String yesOrNo(boolean yes) {
        return yes ? "Yes" : "No";
    }

    /** A change of speed, such as "+50%", or "Normal". */
    private static String speed(double bonus) {
        return bonus == 0 ? "Normal" : (bonus > 0 ? "+" : "-") + percent(Math.abs(bonus));
    }

    /** How often a hp is lost, such as "1 every 0.50 s", or "None". */
    private static String hpLoss(double perTick) {
        return perTick == 0 ? "None" : "1 every " + seconds(1 / perTick);
    }

    private static List<Section> sections(StatusType type) {
        return switch (type) {
            case STUN -> List.of(
                    new Section("What it does",
                            "Stars circle over your head: you can neither walk, jump, attack, "
                                    + "use items nor raise a shield, and a raised shield comes "
                                    + "down."),
                    new Section("Where it comes from",
                            "Parrying an attack stuns whoever made it for "
                                    + seconds(GameSettings.STUN_TICKS) + ". A golem's rock "
                                    + "stuns for " + seconds(GameSettings.GOLEM_ROCK_STATUS_TICKS)
                                    + ", and the wave of a charged moonlight sword for "
                                    + seconds(GameSettings.SWORD_WAVE_STUN_TICKS) + "."));
            case INVINCIBLE -> List.of(
                    new Section("What it does",
                            "Golden light streams from your body: attacks do nothing to you. "
                                    + "You can still be put under a status by other means."),
                    new Section("Where it comes from",
                            "Gaining a level makes you invincible for "
                                    + seconds(GameSettings.INVINCIBLE_TICKS)
                                    + ", and a parry for "
                                    + seconds(GameSettings.PARRY_REWARD_TICKS)
                                    + ". Charging a ranged weapon in the air after a hammer's "
                                    + "bounce makes you invincible while the charge lasts, and "
                                    + "for " + seconds(GameSettings.HOVER_INVINCIBLE_TICKS)
                                    + " at most after it."));
            case PURIFY -> List.of(
                    new Section("What it does",
                            "Every negative status on you, such as being stunned, bound, "
                                    + "drained or burning, is taken away at once, and none "
                                    + "stays on you while this lasts."),
                    new Section("Where it comes from",
                            "A parry purifies you for "
                                    + seconds(GameSettings.PARRY_REWARD_TICKS) + "."));
            case BIND -> List.of(
                    new Section("What it does",
                            "A web holds you: you cannot walk, jump or raise a shield, nor "
                                    + "parry with one already raised. You can still turn and "
                                    + "attack."),
                    new Section("Where it comes from",
                            "A bat's web binds you for "
                                    + seconds(GameSettings.BAT_WEB_STATUS_TICKS) + "."));
            case DRAIN -> List.of(
                    new Section("What it does",
                            "Dark magic eats at you: you lose 1 hp every "
                                    + seconds(GameSettings.DRAIN_TICKS_PER_HP)
                                    + ", but can do everything else as usual."),
                    new Section("Where it comes from",
                            "A shadow mage's dark bolt drains you for "
                                    + seconds(GameSettings.DARK_BOLT_STATUS_TICKS) + "."));
            case BURN -> List.of(
                    new Section("What it does",
                            "You lose 1 hp every " + seconds(GameSettings.BURN_TICKS_PER_HP)
                                    + " and run about in a panic, "
                                    + percent(GameSettings.BURN_SPEED_BONUS)
                                    + " faster than usual, whatever you try to do: every "
                                    + "now and then you run on or turn off some other way. "
                                    + "You can neither attack, use items nor raise a "
                                    + "shield."),
                    new Section("Where it comes from",
                            "The fire spear sets everyone it passes through on fire for "
                                    + seconds(GameSettings.SPEAR_BURN_TICKS) + "."));
            case SHOCK -> List.of(
                    new Section("What it does",
                            "Sparks crackle over you: you move "
                                    + percent(GameSettings.SHOCK_SLOWDOWN)
                                    + " slower, but can do everything else as usual."),
                    new Section("Where it comes from",
                            "The blast of an electromagnetic arrow shocks everyone within "
                                    + Units.blocks(GameSettings.ELECTRO_BLAST_RADIUS) + " for "
                                    + seconds(GameSettings.SHOCK_TICKS) + "."));
            default -> List.of();
        };
    }
}
