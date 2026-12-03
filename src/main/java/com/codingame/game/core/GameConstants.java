package com.codingame.game.core;

/**
 * Shared immutable rule constants, archetypes, troop profiles, and deterministic combat math
 * for Ironblood Chronicles: The Captive's Raid.
 */
public final class GameConstants {
    private GameConstants() {
    }

    public static final int ROLE_HEROES = 0;
    public static final int ROLE_OVERLORD = 1;

    // Zone types
    public static final int ZONE_CLEARING = 0;
    public static final int ZONE_HUT = 1;
    public static final int ZONE_SANCTUM = 2;
    public static final int ZONE_EXIT = 3;
    public static final int ZONE_REINFORCEMENT = 4;

    // Zone model saturation capacities (based on circular miniature bases per zone polygon)
    public static final int ZONE_CAPACITY_HUT = 5;
    public static final int ZONE_CAPACITY_OPEN = 6;

    public static int getZoneCapacity(int zoneType) {
        return (zoneType == ZONE_HUT) ? ZONE_CAPACITY_HUT : ZONE_CAPACITY_OPEN;
    }

    // Captive states
    public static final int CAPTIVE_HIDDEN = 0;
    public static final int CAPTIVE_DROPPED = 1;
    public static final int CAPTIVE_CARRIED = 2;
    public static final int CAPTIVE_ESCAPED = 3;

    // Hero stances
    public static final int STANCE_ACTIVE = 0;
    public static final int STANCE_REST = 1;

    // River tile states
    public static final int TILE_READY = 0;
    public static final int TILE_SLUMBERING = 1;
    public static final int TILE_DEAD = 2;

    // Point-of-interest types sent in turn inputs
    public static final int POI_HUT = 0;
    public static final int POI_CHEST = 1;

    // Deterministic combat die tiers
    public static final int TIER_NONE = 0;
    public static final int TIER_YELLOW = 1;
    public static final int TIER_ORANGE = 2;
    public static final int TIER_RED = 3;

    // Shared economy and exertion limits
    public static final int EXERT_MOVE = 2;
    public static final int EXERT_MANIP = 2;
    public static final int MAX_ACTIVATIONS_PER_TURN = 2;
    public static final int DREDGE_COST = 2;
    public static final int HERO_ACTIVE_RECOVER = 2;
    public static final int HERO_REST_RECOVER = 5;

    // Conan PDF equipment catalog (pp. 10-11) & Hero encumbrance limits
    public static final int ITEM_NONE = 0;
    public static final int ITEM_WEAPON = 1;        // Épée de Conan (+1 melee tier, w2)
    public static final int ITEM_SHIELD = 2;        // Bouclier (+1 armor, w2)
    public static final int ITEM_POTION = 3;        // Potion de vie (+2 wounds->fatigue or fatigue->reserve, w0)
    public static final int ITEM_LEATHER_ARMOR = 4; // Armure de cuir (+1 armor, w2)
    public static final int ITEM_CHAINMAIL = 5;     // Cotte de maille (+2 armor, w3)
    public static final int ITEM_BATTLE_AXE = 6;    // Hache de bataille (+1 melee tier, w3)
    public static final int ITEM_CROSSBOW = 7;      // Arbalète (+1 ranged tier, w3)
    public static final int ITEM_DAGGER = 8;        // Kriss (starter light blade, w1)
    public static final int ITEM_STAFF = 9;         // Bâton de Mitra (starter mystic staff, w2)
    public static final int ITEM_BOW = 10;          // Arc bossonien (starter bow, w2)
    public static final int ITEM_EXPLOSIVE_ORB = 11;// Orbe explosif (AoE 2 dmg on DROP, w1)

    public static final int HERO_MAX_CARRY_WEIGHT = 6;
    public static final int WEIGHT_CAPTIVE = 3;
    public static final int WEIGHT_GEAR = 2;

    public static int itemWeight(int item) {
        return switch (item) {
            case ITEM_DAGGER, ITEM_EXPLOSIVE_ORB -> 1;
            case ITEM_WEAPON, ITEM_SHIELD, ITEM_LEATHER_ARMOR, ITEM_STAFF, ITEM_BOW -> 2;
            case ITEM_CHAINMAIL, ITEM_BATTLE_AXE, ITEM_CROSSBOW -> 3;
            default -> 0;
        };
    }

    public static String itemShortTag(int item) {
        return switch (item) {
            case ITEM_WEAPON -> "SWORD";
            case ITEM_SHIELD -> "SHIELD";
            case ITEM_POTION -> "POTION";
            case ITEM_LEATHER_ARMOR -> "LEATHER";
            case ITEM_CHAINMAIL -> "MAIL";
            case ITEM_BATTLE_AXE -> "AXE";
            case ITEM_CROSSBOW -> "XBOW";
            case ITEM_DAGGER -> "KRISS";
            case ITEM_STAFF -> "STAFF";
            case ITEM_BOW -> "BOW";
            case ITEM_EXPLOSIVE_ORB -> "ORB";
            default -> "";
        };
    }

    public static String itemDisplayName(int item) {
        return switch (item) {
            case ITEM_WEAPON -> "Épée Hyborienne (+1M)";
            case ITEM_SHIELD -> "Bouclier (+1A)";
            case ITEM_POTION -> "Potion de vie (+2 HP)";
            case ITEM_LEATHER_ARMOR -> "Armure de cuir (+1A)";
            case ITEM_CHAINMAIL -> "Cotte de maille (+2A)";
            case ITEM_BATTLE_AXE -> "Hache de bataille (+1M)";
            case ITEM_CROSSBOW -> "Arbalète (+1R)";
            case ITEM_DAGGER -> "Kriss";
            case ITEM_STAFF -> "Bâton de Mitra";
            case ITEM_BOW -> "Arc bossonien";
            case ITEM_EXPLOSIVE_ORB -> "Orbe explosif (2 AoE)";
            default -> "None";
        };
    }

    public static int starterItemFor(String archetype) {
        return switch (archetype) {
            case "BARBARIAN" -> ITEM_WEAPON;
            case "SCOUT" -> ITEM_DAGGER;
            case "MYSTIC" -> ITEM_STAFF;
            case "HUNTRESS" -> ITEM_BOW;
            default -> ITEM_NONE;
        };
    }

    public static int maxCarryWeightFor(String archetype) {
        return switch (archetype) {
            case "BARBARIAN" -> 8;
            case "HUNTRESS" -> 7;
            default -> 6;
        };
    }

    public static int encumbranceThresholdFor(String archetype) {
        return maxCarryWeightFor(archetype) - 2;
    }

    /**
     * Computes deterministic combat hits for the given weapon tier and committed gems.
     */
    public static int calcHits(int tier, int gems) {
        if (gems <= 0) {
            return 0;
        }
        return switch (tier) {
            case TIER_YELLOW -> gems + (gems >= 3 ? 1 : 0);
            case TIER_ORANGE -> gems * 2;
            case TIER_RED -> gems * 3;
            default -> 0;
        };
    }

    /**
     * Static template defining one playable Hero archetype.
     */
    public static final class HeroTemplate {
        public final String archetype;
        public final int totalGems;
        public final int freeMove;
        public final int meleeTier;
        public final int rangedTier;
        public final int armor;
        public final int exertMove;
        public final int exertMelee;
        public final int exertRanged;
        public final int exertManip;
        public final String skill;
        public final String sprite;

        private HeroTemplate(String archetype, int totalGems, int freeMove, int meleeTier,
                             int rangedTier, int armor, int exertMove, int exertMelee,
                             int exertRanged, int exertManip, String skill, String sprite) {
            this.archetype = archetype;
            this.totalGems = totalGems;
            this.freeMove = freeMove;
            this.meleeTier = meleeTier;
            this.rangedTier = rangedTier;
            this.armor = armor;
            this.exertMove = exertMove;
            this.exertMelee = exertMelee;
            this.exertRanged = exertRanged;
            this.exertManip = exertManip;
            this.skill = skill;
            this.sprite = sprite;
        }
    }

    public static final HeroTemplate HERO_BARBARIAN = new HeroTemplate(
        "BARBARIAN", 13, 2, TIER_RED, TIER_NONE, 1, EXERT_MOVE, 4, 0, EXERT_MANIP, "CLEAVE", "token_barbarian.png");
    public static final HeroTemplate HERO_SCOUT = new HeroTemplate(
        "SCOUT", 12, 3, TIER_ORANGE, TIER_YELLOW, 0, EXERT_MOVE, 3, 2, EXERT_MANIP, "EVASIVE", "token_scout.png");
    public static final HeroTemplate HERO_MYSTIC = new HeroTemplate(
        "MYSTIC", 12, 2, TIER_YELLOW, TIER_RED, 0, EXERT_MOVE, 2, 4, EXERT_MANIP, "WARD", "token_mystic.png");
    public static final HeroTemplate HERO_HUNTRESS = new HeroTemplate(
        "HUNTRESS", 12, 2, TIER_ORANGE, TIER_ORANGE, 1, EXERT_MOVE, 3, 3, EXERT_MANIP, "GUARD", "token_huntress.png");

    /**
     * Static template defining one Overlord unit tile or event tile in the Runic River.
     */
    public static final class UnitTemplate {
        public final String unitType;
        public final int maxModels;
        public final int hp;
        public final int armor;
        public final int attackPower;
        public final int attackRange;
        public final int movePoints;
        public final int reinforceCost;
        public final String sprite;

        private UnitTemplate(String unitType, int maxModels, int hp, int armor,
                             int attackPower, int attackRange, int movePoints,
                             int reinforceCost, String sprite) {
            this.unitType = unitType;
            this.maxModels = maxModels;
            this.hp = hp;
            this.armor = armor;
            this.attackPower = attackPower;
            this.attackRange = attackRange;
            this.movePoints = movePoints;
            this.reinforceCost = reinforceCost;
            this.sprite = sprite;
        }
    }

    public static final UnitTemplate UNIT_GUARD = new UnitTemplate(
        "GUARD", 2, 2, 1, 3, 1, 2, 2, "token_guard.png");
    public static final UnitTemplate UNIT_ARCHER = new UnitTemplate(
        "ARCHER", 2, 1, 0, 3, 2, 2, 2, "token_archer.png");
    public static final UnitTemplate UNIT_BEAST = new UnitTemplate(
        "BEAST", 2, 2, 0, 2, 1, 3, 2, "token_beast.png");
    public static final UnitTemplate UNIT_BRUTE = new UnitTemplate(
        "BRUTE", 1, 5, 2, 4, 1, 2, 3, "token_brute.png");
    public static final UnitTemplate UNIT_BOSS = new UnitTemplate(
        "BOSS", 1, 10, 2, 4, 2, 2, 99, "token_boss.png");
    public static final UnitTemplate UNIT_EVENT = new UnitTemplate(
        "EVENT", 0, 0, 0, 0, 0, 0, 99, "torch.png");
}
