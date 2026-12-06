package game.interactor.wiki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.entityStates.StatusType;
import game.interactor.gameModel.items.weapons.Weapon;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.inventorysystem.InventorySystem;
import game.interactor.wiki.WikiPage.Stat;
import game.interactor.gameModel.core.GameSettings;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The wiki's pages: one for every weapon and mob, their figures the game's own. */
class WikiPagesTest {

  private final TextureFactory textures = new TextureFactory();
  private final WeaponPages weapons = new WeaponPages(textures);

  @BeforeEach
  @AfterEach
  void forgetEveryone() {
    InteractiveSystem.reset();
  }

  private static String stat(WikiPage page, String label) {
    return page.stats().stream().filter(stat -> stat.label().equals(label))
        .map(Stat::value).findFirst().orElseThrow(() -> new AssertionError(label));
  }

  private static String text(WikiPage page) {
    StringBuilder all = new StringBuilder();
    page.sections().forEach(section -> all.append(section.text()).append('\n'));
    return all.toString();
  }

  private WikiPage weapon(String name) {
    return weapons.page(InventorySystem.getWeapon(name), Skin.DEFAULT);
  }

  @Test
  void everyWeaponHasAPageWithItsWholePanelAndHowToUseIt() {
    List<WikiPage> pages = weapons.pages(Skin.DEFAULT);
    assertEquals(InventorySystem.getWeapons().size() + 1, pages.size(), "and the shield");
    assertEquals("Shield", pages.getLast().title());
    for (WikiPage page : pages.subList(0, pages.size() - 1)) {
      assertEquals(List.of("Type", "Attack", "Damage type", "Damage", "Range", "Knockback",
              "Attack interval", "DPS (one target)"),
          page.stats().stream().map(Stat::label).toList(), page.title());
      assertNotNull(page.picture().getImage(), page.title());
      assertFalse(page.sections().isEmpty(), page.title());
    }
  }

  @Test
  void theManualSaysWhatEveryKeyDoesWithTheSettingsFigures() {
    List<WikiPage> pages = new OperationPages(textures).pages(Skin.DEFAULT);
    assertEquals(List.of("Moving", "Jumping", "Attacking", "Switching Weapons", "Using Items",
            "Shield and Parry", "Hammer Bounce", "Menu"),
        pages.stream().map(WikiPage::title).toList());
    StringBuilder all = new StringBuilder();
    for (WikiPage page : pages) {
      assertNotNull(page.picture().getImage(), page.title());
      assertFalse(page.stats().isEmpty(), page.title());
      assertFalse(page.sections().isEmpty(), page.title());
      page.stats().forEach(stat -> all.append(stat.value()).append('\n'));
    }
    for (String key : List.of("W A S D", "Hold Shift", "Space", "J", "Z", "Hold K", "E", "Q",
        "1-9", "Esc or M")) {
      assertTrue(all.toString().contains(key), key);
    }
    WikiPage bounce = pages.get(6);
    assertEquals(String.valueOf(GameSettings.HAMMER_JUMP_DAMAGE), stat(bounce, "Smash damage"));
    assertTrue(text(bounce).contains("invincible"));
    assertEquals(GameSettings.POTION_HEALING + " hp", stat(pages.get(4), "Potion heals"));
  }

  @Test
  void everyStatusWithAnEffectHasAPageWithItsEffectAndWhereItComesFrom() {
    List<WikiPage> pages = new StatusPages(textures).pages();
    assertEquals(Arrays.stream(StatusType.values())
        .filter(type -> type.create().getTexturePath() != null).count(), pages.size());
    for (WikiPage page : pages) {
      assertNotNull(page.picture().getImage(), page.title());
      assertEquals(List.of("Kind", "Usual duration", "Can move", "Can act", "Can raise shield",
              "Speed", "HP loss", "Damage taken"),
          page.stats().stream().map(Stat::label).toList(), page.title());
      assertTrue(page.sections().stream()
          .anyMatch(section -> section.heading().equals("Where it comes from")), page.title());
    }
  }

  @Test
  void statusFiguresComeFromTheStatusesAndTheSettings() {
    StatusPages statuses = new StatusPages(textures);
    WikiPage burn = statuses.page(StatusType.BURN);
    assertEquals("Negative", stat(burn, "Kind"));
    assertEquals("No", stat(burn, "Can act"));
    assertEquals(String.format(java.util.Locale.ROOT, "+%.0f%%",
        GameSettings.BURN_SPEED_BONUS * 100), stat(burn, "Speed"));
    assertEquals(String.format(java.util.Locale.ROOT, "1 every %.2f s",
        GameSettings.BURN_TICKS_PER_HP / (double) GameSettings.FPS), stat(burn, "HP loss"));
    WikiPage invincible = statuses.page(StatusType.INVINCIBLE);
    assertEquals("Positive", stat(invincible, "Kind"));
    assertEquals("None", stat(invincible, "Damage taken"));
    assertTrue(text(statuses.page(StatusType.BIND))
        .contains(String.format(java.util.Locale.ROOT, "%.2f s",
            GameSettings.BAT_WEB_STATUS_TICKS / (double) GameSettings.FPS)));
  }

  @Test
  void theShieldsPageSaysHowToBlockAndParryWithTheSettingsFigures() {
    WikiPage shield = weapons.shieldPage(Skin.DEFAULT);
    assertNotNull(shield.picture().getImage());
    assertEquals(String.format(java.util.Locale.ROOT, "%.2f s",
        GameSettings.PARRY_TICKS / (double) GameSettings.FPS), stat(shield, "Parry window"));
    assertEquals(String.format(java.util.Locale.ROOT, "%.0f%%",
        (1 - GameSettings.SHIELD_DAMAGE_SHARE) * 100), stat(shield, "Damage blocked"));
    assertTrue(text(shield).contains("Hold K"));
    assertTrue(shield.sections().stream().anyMatch(section -> section.heading().equals("Parry")));
  }

  @Test
  void figuresAreInBlocksAndSecondsFromTheSettings() {
    WikiPage sword = weapon("sword");
    assertEquals(String.format(java.util.Locale.ROOT, "%.1f blocks",
        GameSettings.SWORD_RANGE / 64.0), stat(sword, "Range"));
    assertEquals(String.format(java.util.Locale.ROOT, "%.2f s",
        GameSettings.SWORD_ATTACK_INTERVAL / (double) GameSettings.FPS),
        stat(sword, "Attack interval"));
    assertEquals(String.valueOf(GameSettings.SWORD_DAMAGE), stat(sword, "Damage"));
    assertEquals("Magic", stat(weapon("moonlightsword"), "Damage type"));
    assertEquals("Ranged", stat(weapon("spear"), "Type"));
    assertTrue(text(weapon("hammer")).contains(GameSettings.HAMMER_JUMP_DAMAGE + " damage"));
  }

  @Test
  void dpsCountsTheChargeTheAnimationAndTheIntervalOfTheUsualAttack() {
    Weapon sword = InventorySystem.getWeapon("sword");
    int swing = textures.loadTexture("textures/player/default/attackdown-sword", 45, 64)
        .getDurationTicks();
    assertEquals(swing + GameSettings.SWORD_ATTACK_INTERVAL, weapons.cycleTicks(sword, Skin.DEFAULT));
    assertEquals(GameSettings.SWORD_DAMAGE * 60.0 / (swing + GameSettings.SWORD_ATTACK_INTERVAL),
        weapons.damagePerSecond(sword, Skin.DEFAULT), 1e-9);

    Weapon staff = InventorySystem.getWeapon("staff");
    int release = textures.loadTexture("textures/player/default/attackdown-staff", 45, 64)
        .getDurationTicks();
    assertEquals(GameSettings.STAFF_CHARGE_TICKS + release + GameSettings.STAFF_ATTACK_INTERVAL,
        weapons.cycleTicks(staff, Skin.DEFAULT));

    Weapon moonlight = InventorySystem.getWeapon("moonlightsword");
    int slash = textures.loadTexture(
        "textures/player/default/attackdown-moonlightswordslash", 45, 64).getDurationTicks();
    assertEquals(slash + GameSettings.MOONLIGHT_SWORD_ATTACK_INTERVAL,
        weapons.cycleTicks(moonlight, Skin.DEFAULT), "its usual slash, not the charged one");
  }

  @Test
  void everyMobHasAPageAndNoneIsLeftInTheWorld() {
    List<WikiPage> pages = new MobPages(textures).pages();
    assertEquals(EntityType.values().length - 1, pages.size());
    for (WikiPage page : pages) {
      assertEquals(List.of("Attack", "Defense", "Magic resist", "HP", "Speed"),
          page.stats().stream().map(Stat::label).toList(), page.title());
      assertNotNull(page.picture().getImage(), page.title());
      assertFalse(page.sections().isEmpty(), page.title());
    }
    Player player = new Player("me", textures);
    assertTrue(InteractiveSystem.findEnemies(player, 1e9).isEmpty(), "they were only looked at");
  }

  @Test
  void aMobsPageSaysWhatItDoesWithTheSettingsOwnNumbers() {
    MobPages mobs = new MobPages(textures);
    WikiPage mage = mobs.page(EntityType.SHADOW_MAGE);
    assertEquals("Shadow Mage", mage.title());
    assertTrue(text(mage).contains(GameSettings.SHADOW_MAGE_THRUST_DAMAGE + " magic damage"));
    assertEquals(GameSettings.SHADOW_MAGE_MAGIC_RESIST + "%", stat(mage, "Magic resist"));
    assertEquals(String.valueOf(GameSettings.SHADOW_MAGE_HP), stat(mage, "HP"));
    assertTrue(text(mobs.page(EntityType.LASER_SNIPER)).contains("2.0 times as long"));
    assertTrue(Arrays.stream(EntityType.values()).filter(type -> type != EntityType.PLAYER)
        .allMatch(type -> stat(mobs.page(type), "Speed").endsWith("blocks/s")));
  }
}
