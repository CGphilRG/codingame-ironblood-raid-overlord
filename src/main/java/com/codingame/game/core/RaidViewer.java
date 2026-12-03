package com.codingame.game.core;

import com.codingame.game.core.RaidModels.Enemy;
import com.codingame.game.core.RaidModels.EventFx;
import com.codingame.game.core.RaidModels.Hero;
import com.codingame.game.core.RaidModels.RaidState;
import com.codingame.game.core.RaidModels.RiverTile;
import com.codingame.game.core.RaidModels.Zone;
import com.codingame.gameengine.module.entities.Circle;
import com.codingame.gameengine.module.entities.Curve;
import com.codingame.gameengine.module.entities.GraphicEntityModule;
import com.codingame.gameengine.module.entities.Group;
import com.codingame.gameengine.module.entities.Line;
import com.codingame.gameengine.module.entities.Polygon;
import com.codingame.gameengine.module.entities.Rectangle;
import com.codingame.gameengine.module.entities.Sprite;
import com.codingame.gameengine.module.entities.Text;
import com.codingame.gameengine.module.toggle.ToggleModule;
import com.codingame.gameengine.module.tooltip.TooltipModule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared 1920x1080 PixiJS viewer driving Zone board rendering, RPG Sprite / Geometric Debug toggle,
 * Hero & Overlord gem dashboards, and the animated horizontal Runic River conveyor (< 190 entities).
 */
public final class RaidViewer {
    private static final int MAP_X = 415;
    private static final int MAP_Y = 102;
    private static final int MAP_W = 1090;
    private static final int MAP_H = 740;
    private static final int RIVER_Y = 865;

    private final GraphicEntityModule graphic;
    private final TooltipModule tooltips;
    private final ToggleModule toggle;
    private final RaidEngine engine;
    private final int viewerRole;

    private int cellW;
    private int cellH;
    private int unitSize;
    private int entityCount = 0;

    private Text turnText;
    private Text objectiveText;
    private Text scoreText;

    // Left Hero Cards (up to 3 heroes)
    private final List<Rectangle> heroCards = new ArrayList<>();
    private final List<Sprite> heroHudSprites = new ArrayList<>();
    private final List<Group> heroCaptiveBadges = new ArrayList<>();
    private final List<Text> heroTitles = new ArrayList<>();
    private final List<Text> heroGearTexts = new ArrayList<>();
    private final List<Text> heroStatsRow1 = new ArrayList<>();
    private final List<Text> heroStatsRow2 = new ArrayList<>();

    // Right Overlord Panel
    private Sprite overlordHudSprite;
    private Text overlordStatsRow1;
    private Text overlordStatsRow2;
    private Text overlordWoundsText;
    private Text battleLogText;
    private final List<Rectangle> turnTrackRects = new ArrayList<>();
    private final List<Text> turnTrackTexts = new ArrayList<>();

    // Map Zone & Prop graphics
    private final List<Group> zoneGroups = new ArrayList<>();
    private final List<Text> zoneLabels = new ArrayList<>();
    private final List<Rectangle> zoneDebugRects = new ArrayList<>();
    private final Map<Integer, Sprite> hutMarkerSprites = new HashMap<>();
    private final Map<Integer, Sprite> chestMarkerSprites = new HashMap<>();
    private Group captiveGroup;
    private static final int MAX_GROUND_MARKERS = 4;
    private final Group[] groundItemGroups = new Group[MAX_GROUND_MARKERS];
    private final Text[] groundItemTexts = new Text[MAX_GROUND_MARKERS];

    // Mobile unit tokens
    private final List<Group> heroGroups = new ArrayList<>();
    private final List<Text> heroBadgeTexts = new ArrayList<>();
    private final List<Group> enemyGroups = new ArrayList<>();
    private final List<Text> enemyBadgeTexts = new ArrayList<>();

    // Runic River cards indexed by tileId
    private final List<Group> riverTileGroups = new ArrayList<>();
    private final List<Rectangle> riverTileRects = new ArrayList<>();
    private final List<Text> riverTileTexts = new ArrayList<>();

    // Pooled animation FX
    private static final int MAX_COMBAT_FX = 3;
    private Sprite fxSlash;
    private Sprite fxBolt;
    private Sprite fxHeal;
    private final Line[] attackLines = new Line[MAX_COMBAT_FX];
    private final Circle[] hitRings = new Circle[MAX_COMBAT_FX];
    private final Text[] dmgPopups = new Text[MAX_COMBAT_FX];

    // End-of-game Victory/Defeat banner
    private Group endBannerGroup;
    private Rectangle endBannerRect;
    private Text endTitleText;
    private Text endReasonText;

    // Exact last-placed coordinates & alive snapshots for hit/death animations
    private int[] heroX;
    private int[] heroY;
    private boolean[] prevHeroAlive;
    private int[] enemyX;
    private int[] enemyY;
    private boolean[] prevEnemyAlive;

    public RaidViewer(GraphicEntityModule graphic, TooltipModule tooltips, ToggleModule toggle,
                      RaidEngine engine, int viewerRole) {
        this.graphic = graphic;
        this.tooltips = tooltips;
        this.toggle = toggle;
        this.engine = engine;
        this.viewerRole = viewerRole;
    }

    public int getEntityCount() {
        return entityCount;
    }

    /**
     * Allocates all static and reusable dynamic PixiJS entities at init() within the <200 entity budget.
     */
    public void initView(String titleLabel) {
        RaidState state = engine.getState();
        cellW = Math.min(265, (MAP_W - 20) / state.cols);
        cellH = Math.min(240, (MAP_H - 20) / state.rows);
        int slotW = (cellW - 24) / 3;
        int slotH = (cellH - 24) / 2;
        unitSize = Math.max(42, Math.min(76, Math.min(slotW - 6, slotH - 6)));

        heroX = new int[state.heroes.size()];
        heroY = new int[state.heroes.size()];
        prevHeroAlive = new boolean[state.heroes.size()];
        for (Hero h : state.heroes) prevHeroAlive[h.id] = h.alive;
        enemyX = new int[state.enemies.size()];
        enemyY = new int[state.enemies.size()];
        prevEnemyAlive = new boolean[state.enemies.size()];
        for (Enemy e : state.enemies) prevEnemyAlive[e.id] = e.alive;

        createHeaderAndBackdrop(state, titleLabel);
        createHeroDashboard(state);
        createOverlordDashboard(state);
        createZoneGrid(state);
        createUnitTokens(state);
        createRiverBar(state);
        createFxSprites();

        refreshState(false, false);
    }

    private void createHeaderAndBackdrop(RaidState state, String titleLabel) {
        graphic.createSprite()
            .setImage("background.jpg")
            .setX(0).setY(0)
            .setBaseWidth(1920).setBaseHeight(1080)
            .setAlpha(0.32)
            .setZIndex(0);
        entityCount++;

        graphic.createRectangle()
            .setX(0).setY(0).setWidth(1920).setHeight(84)
            .setFillColor(0x0f172a).setFillAlpha(0.92)
            .setZIndex(2);
        entityCount++;

        graphic.createText(titleLabel)
            .setX(28).setY(42).setAnchorY(0.5)
            .setFontFamily("Lato").setFontSize(34).setFontWeight(Text.FontWeight.BOLD)
            .setFillColor(0xfbbf24)
            .setZIndex(4);
        entityCount++;

        turnText = graphic.createText("ROUND 1 / " + state.maxRounds)
            .setX(960).setY(42).setAnchor(0.5)
            .setFontFamily("Lato").setFontSize(38).setFontWeight(Text.FontWeight.BOLDER)
            .setFillColor(0xffffff).setStrokeColor(0x000000).setStrokeThickness(4)
            .setZIndex(5);
        entityCount++;

        objectiveText = graphic.createText("CAPTIVE: HIDDEN | BOSS: ALIVE")
            .setX(1235).setY(42).setAnchorY(0.5)
            .setFontFamily("Lato").setFontSize(26).setFontWeight(Text.FontWeight.BOLD)
            .setFillColor(0x93c5fd)
            .setZIndex(4);
        entityCount++;

        scoreText = graphic.createText("SCORE: 0")
            .setX(1892).setY(42).setAnchorX(1.0).setAnchorY(0.5)
            .setFontFamily("Lato").setFontSize(28).setFontWeight(Text.FontWeight.BOLD)
            .setFillColor(0x86efac)
            .setZIndex(4);
        entityCount++;
    }

    private void createHeroDashboard(RaidState state) {
        graphic.createRectangle()
            .setX(18).setY(MAP_Y).setWidth(378).setHeight(960)
            .setFillColor(0x0f172a).setFillAlpha(0.86)
            .setLineColor(0x3b82f6).setLineWidth(2)
            .setZIndex(2);
        entityCount++;

        graphic.createText("HERO SQUAD (GEMS)")
            .setX(207).setY(MAP_Y + 34).setAnchor(0.5)
            .setFontFamily("Lato").setFontSize(24).setFontWeight(Text.FontWeight.BOLD)
            .setFillColor(0x60a5fa)
            .setZIndex(4);
        entityCount++;

        int cardH = 260;
        for (int i = 0; i < state.heroes.size(); i++) {
            Hero h = state.heroes.get(i);
            int cy = MAP_Y + 72 + i * (cardH + 16);

            graphic.createSprite()
                .setImage(cardPortraitFor(h.sprite, h.archetype))
                .setX(37).setY(cy + 3)
                .setBaseWidth(340).setBaseHeight(cardH - 6)
                .setZIndex(3);
            entityCount++;

            Rectangle card = graphic.createRectangle()
                .setX(34).setY(cy).setWidth(346).setHeight(cardH)
                .setFillColor(0x1e293b).setFillAlpha(0.15)
                .setLineColor(0x60a5fa).setLineWidth(3)
                .setZIndex(4);
            heroCards.add(card);
            entityCount++;

            Sprite hud = graphic.createSprite()
                .setImage("hud_hero_icons.png")
                .setX(37).setY(cy + 138)
                .setBaseWidth(340).setBaseHeight(114)
                .setZIndex(4);
            heroHudSprites.add(hud);
            entityCount++;

            Text title = graphic.createText("H" + h.id + " " + h.archetype + "\n[" + h.skill + "]")
                .setX(46).setY(cy + 10)
                .setFontFamily("Lato").setFontSize(17).setFontWeight(Text.FontWeight.BOLDER)
                .setFillColor(0xf8fafc).setStrokeColor(0x000000).setStrokeThickness(4)
                .setZIndex(5);
            heroTitles.add(title);
            entityCount++;

            Circle capOuter = graphic.createCircle()
                .setRadius(29)
                .setFillColor(0xfacc15).setFillAlpha(0.22)
                .setLineColor(0xfacc15).setLineWidth(3);
            Circle capInner = graphic.createCircle()
                .setRadius(25)
                .setFillColor(0x0f172a).setFillAlpha(0.65)
                .setLineColor(0xfef08a).setLineWidth(2);
            Sprite capImg = graphic.createSprite()
                .setImage("token_captive.png")
                .setAnchor(0.5)
                .setBaseWidth(50).setBaseHeight(50);
            Group capBadge = graphic.createGroup(capOuter, capInner, capImg)
                .setX(34 + 346 - 34).setY(cy + 34)
                .setVisible(false)
                .setZIndex(6);
            heroCaptiveBadges.add(capBadge);
            entityCount += 4;

            Text gearTxt = graphic.createText("")
                .setX(46).setY(cy + 64)
                .setFontFamily("Lato").setFontSize(13).setFontWeight(Text.FontWeight.BOLDER)
                .setFillColor(0xfacc15).setStrokeColor(0x000000).setStrokeThickness(3)
                .setZIndex(5);
            heroGearTexts.add(gearTxt);
            entityCount++;

            Text row1 = graphic.createText("")
                .setX(82).setY(cy + 168).setAnchorY(0.5)
                .setFontFamily("Courier New").setFontSize(16).setFontWeight(Text.FontWeight.BOLDER)
                .setFillColor(0xf8fafc).setStrokeColor(0x000000).setStrokeThickness(3)
                .setZIndex(5);
            heroStatsRow1.add(row1);
            entityCount++;

            Text row2 = graphic.createText("")
                .setX(82).setY(cy + 222).setAnchorY(0.5)
                .setFontFamily("Courier New").setFontSize(16).setFontWeight(Text.FontWeight.BOLDER)
                .setFillColor(0xf8fafc).setStrokeColor(0x000000).setStrokeThickness(3)
                .setZIndex(5);
            heroStatsRow2.add(row2);
            entityCount++;
        }
    }

    private void createOverlordDashboard(RaidState state) {
        graphic.createRectangle()
            .setX(1524).setY(MAP_Y).setWidth(378).setHeight(960)
            .setFillColor(0x0f172a).setFillAlpha(0.86)
            .setLineColor(0xef4444).setLineWidth(2)
            .setZIndex(2);
        entityCount++;

        graphic.createText("BOOK OF SKELOS")
            .setX(1713).setY(MAP_Y + 34).setAnchor(0.5)
            .setFontFamily("Lato").setFontSize(23).setFontWeight(Text.FontWeight.BOLD)
            .setFillColor(0xf87171)
            .setZIndex(4);
        entityCount++;

        int cardTop = MAP_Y + 72;
        graphic.createSprite()
            .setImage("card_overlord.jpg")
            .setX(1543).setY(cardTop)
            .setBaseWidth(340).setBaseHeight(354)
            .setZIndex(3);
        entityCount++;

        graphic.createRectangle()
            .setX(1540).setY(cardTop - 3).setWidth(346).setHeight(360)
            .setFillColor(0x0f172a).setFillAlpha(0.12)
            .setLineColor(0xef4444).setLineWidth(3)
            .setZIndex(4);
        entityCount++;

        int hudTop = cardTop + 236;
        overlordHudSprite = graphic.createSprite()
            .setImage("hud_overlord_icons.png")
            .setX(1543).setY(hudTop)
            .setBaseWidth(340).setBaseHeight(114)
            .setZIndex(4);
        entityCount++;

        overlordStatsRow1 = graphic.createText("")
            .setX(1588).setY(hudTop + 30).setAnchorY(0.5)
            .setFontFamily("Courier New").setFontSize(16).setFontWeight(Text.FontWeight.BOLDER)
            .setFillColor(0xf8fafc).setStrokeColor(0x000000).setStrokeThickness(3)
            .setZIndex(5);
        entityCount++;

        overlordStatsRow2 = graphic.createText("")
            .setX(1588).setY(hudTop + 84).setAnchorY(0.5)
            .setFontFamily("Courier New").setFontSize(16).setFontWeight(Text.FontWeight.BOLDER)
            .setFillColor(0xf8fafc).setStrokeColor(0x000000).setStrokeThickness(3)
            .setZIndex(5);
        entityCount++;

        overlordWoundsText = graphic.createText("Hero Wounds Inflicted: 0")
            .setX(1713).setY(cardTop + 390).setAnchor(0.5)
            .setFontFamily("Lato").setFontSize(18).setFontWeight(Text.FontWeight.BOLD)
            .setFillColor(0xfca5a5)
            .setZIndex(4);
        entityCount++;

        battleLogText = graphic.createText("")
            .setX(1542).setY(cardTop + 435)
            .setFontFamily("Lato").setFontSize(17)
            .setFillColor(0xfde68a)
            .setZIndex(4);
        entityCount++;

        graphic.createText("TURN TRACK (OVERLORD WINS: " + state.maxRounds + ")")
            .setX(1713).setY(MAP_Y + 610).setAnchor(0.5)
            .setFontFamily("Lato").setFontSize(16).setFontWeight(Text.FontWeight.BOLD)
            .setFillColor(0xfca5a5)
            .setZIndex(4);
        entityCount++;

        int perRow = (state.maxRounds + 1) / 2;
        int maxTrackW = 340;
        int gap = (perRow >= 6) ? 6 : 8;
        int boxW = Math.min(60, (maxTrackW - (perRow - 1) * gap) / perRow);
        int boxH = 54;
        int fontSize = (boxW < 52) ? 19 : 22;
        int startX = 1713 - (perRow * boxW + (perRow - 1) * gap) / 2;
        for (int r = 0; r < state.maxRounds; r++) {
            int row = r / perRow;
            int col = r % perRow;
            int bx = startX + col * (boxW + gap);
            int by = MAP_Y + 640 + row * (boxH + 12);
            Rectangle tr = graphic.createRectangle()
                .setX(bx).setY(by).setWidth(boxW).setHeight(boxH)
                .setFillColor(0x0f172a).setLineColor(0x7f1d1d).setLineWidth(2)
                .setZIndex(3);
            turnTrackRects.add(tr);
            Text tt = graphic.createText(String.valueOf(r + 1))
                .setX(bx + boxW / 2).setY(by + boxH / 2).setAnchor(0.5)
                .setFontFamily("Lato").setFontSize(fontSize).setFontWeight(Text.FontWeight.BOLDER)
                .setFillColor(0xfca5a5)
                .setZIndex(4);
            turnTrackTexts.add(tt);
            entityCount += 2;
        }
    }

    private void createZoneGrid(RaidState state) {
        for (Zone z : state.zones) {
            int cx = zoneCenterX(state, z.gx);
            int cy = zoneCenterY(state, z.gy);

            String spriteImg = switch (z.type) {
                case GameConstants.ZONE_EXIT -> "zone_exit.png";
                case GameConstants.ZONE_HUT -> "zone_hut.png";
                case GameConstants.ZONE_SANCTUM -> "zone_sanctum.png";
                case GameConstants.ZONE_REINFORCEMENT -> "zone_reinf.png";
                default -> "zone_courtyard.png";
            };
            Sprite sp = graphic.createSprite()
                .setImage(spriteImg)
                .setAnchor(0.5)
                .setBaseWidth(cellW - 8).setBaseHeight(cellH - 8);
            toggle.displayOnToggleState(sp, "renderMode", true);
            entityCount++;

            int dbgColor = zoneBaseColor(z.type);
            Rectangle dbg = graphic.createRectangle()
                .setX(-(cellW - 10) / 2).setY(-(cellH - 10) / 2)
                .setWidth(cellW - 10).setHeight(cellH - 10)
                .setFillColor(dbgColor)
                .setLineColor(0x475569).setLineWidth(3);
            toggle.displayOnToggleState(dbg, "renderMode", false);
            zoneDebugRects.add(dbg);
            entityCount++;

            Text lbl = graphic.createText(buildZoneTag(z))
                .setX(-(cellW - 24) / 2).setY(-(cellH - 22) / 2)
                .setFontFamily("Lato").setFontSize(24).setFontWeight(Text.FontWeight.BOLD)
                .setFillColor(0xffffff).setStrokeColor(0x000000).setStrokeThickness(3);
            toggle.displayOnToggleState(lbl, "renderMode", false);
            zoneLabels.add(lbl);
            entityCount++;

            Group zg = graphic.createGroup(sp, dbg, lbl)
                .setX(cx).setY(cy).setZIndex(2);
            zoneGroups.add(zg);
            entityCount++;

            if (z.type == GameConstants.ZONE_HUT) {
                Sprite torch = graphic.createSprite()
                    .setImage("torch.png")
                    .setAnchor(0.5)
                    .setBaseWidth(38).setBaseHeight(38)
                    .setX(cx + cellW / 4).setY(cy - cellH / 4)
                    .setZIndex(5);
                hutMarkerSprites.put(z.id, torch);
                entityCount++;
            }
            if (z.hasChest) {
                Sprite chest = graphic.createSprite()
                    .setImage("chest_closed.png")
                    .setAnchor(0.5)
                    .setBaseWidth(40).setBaseHeight(40)
                    .setX(cx - cellW / 4).setY(cy + cellH / 4)
                    .setZIndex(5);
                chestMarkerSprites.put(z.id, chest);
                entityCount++;
            }
        }

        // Draw thick iron-banded palisade/masonry barriers between disconnected adjacent cells
        int gridLeft = MAP_X + (MAP_W - state.cols * cellW) / 2;
        int gridTop = MAP_Y + (MAP_H - state.rows * cellH) / 2;
        for (Zone z : state.zones) {
            if (z.gx + 1 < state.cols && z.nEast < 0) {
                graphic.createRectangle()
                    .setX(gridLeft + (z.gx + 1) * cellW - 6)
                    .setY(gridTop + z.gy * cellH + 4)
                    .setWidth(12).setHeight(cellH - 8)
                    .setFillColor(0x3b2f2f).setLineColor(0xd97706).setLineWidth(2)
                    .setZIndex(6);
                entityCount++;
            }
            if (z.gy + 1 < state.rows && z.nSouth < 0) {
                graphic.createRectangle()
                    .setX(gridLeft + z.gx * cellW + 4)
                    .setY(gridTop + (z.gy + 1) * cellH - 6)
                    .setWidth(cellW - 8).setHeight(12)
                    .setFillColor(0x3b2f2f).setLineColor(0xd97706).setLineWidth(2)
                    .setZIndex(6);
                entityCount++;
            }
        }

        // Captive medallion marker
        int capSize = (int) Math.round(unitSize * 0.88);
        Circle capRing = graphic.createCircle()
            .setRadius((int) Math.round(unitSize * 0.48))
            .setFillColor(0xfacc15).setFillAlpha(0.28)
            .setLineColor(0xfacc15).setLineWidth(3);
        Sprite capSprite = graphic.createSprite()
            .setImage("token_captive.png")
            .setAnchor(0.5)
            .setBaseWidth(capSize).setBaseHeight(capSize);
        captiveGroup = graphic.createGroup(capRing, capSprite).setZIndex(14).setVisible(false);
        tooltips.setTooltipText(captiveGroup, "Captive (Objective)");
        entityCount += 3;

        for (int i = 0; i < MAX_GROUND_MARKERS; i++) {
            Rectangle plate = graphic.createRectangle()
                .setX(-34).setY(-14).setWidth(68).setHeight(28)
                .setFillColor(0x451a03).setFillAlpha(0.90)
                .setLineColor(0xf59e0b).setLineWidth(2);
            Text gt = graphic.createText("GEAR")
                .setAnchor(0.5)
                .setFontFamily("Lato").setFontSize(12).setFontWeight(Text.FontWeight.BOLDER)
                .setFillColor(0xfef08a);
            groundItemTexts[i] = gt;
            groundItemGroups[i] = graphic.createGroup(plate, gt).setZIndex(5).setVisible(false);
            entityCount += 3;
        }
    }

    private void createUnitTokens(RaidState state) {
        int heroDbgRadius = Math.max(16, unitSize / 3);
        for (Hero h : state.heroes) {
            Sprite sp = graphic.createSprite()
                .setImage(h.sprite)
                .setAnchor(0.5).setBaseWidth(unitSize).setBaseHeight(unitSize);
            toggle.displayOnToggleState(sp, "renderMode", true);

            Circle dbg = graphic.createCircle()
                .setRadius(heroDbgRadius).setFillColor(0x2563eb).setLineColor(0xffffff).setLineWidth(3);
            toggle.displayOnToggleState(dbg, "renderMode", false);

            Text badge = graphic.createText("H" + h.id)
                .setX(0).setY(unitSize / 2 + 8).setAnchor(0.5)
                .setFontFamily("Lato").setFontSize(16).setFontWeight(Text.FontWeight.BOLDER)
                .setFillColor(0x93c5fd).setStrokeColor(0x000000).setStrokeThickness(3);
            toggle.displayOnToggleState(badge, "renderMode", false);
            heroBadgeTexts.add(badge);

            Group g = graphic.createGroup(sp, dbg, badge).setZIndex(12);
            heroGroups.add(g);
            entityCount += 4;
        }

        for (Enemy e : state.enemies) {
            boolean isBoss = "BOSS".equals(e.unitType);
            int eSize = isBoss ? (int) Math.round(unitSize * 1.12) : (int) Math.round(unitSize * 0.92);
            int dr = isBoss ? Math.max(18, (int) Math.round(unitSize * 0.34))
                            : Math.max(14, (int) Math.round(unitSize * 0.28));

            Sprite sp = graphic.createSprite()
                .setImage(e.sprite)
                .setAnchor(0.5)
                .setBaseWidth(eSize)
                .setBaseHeight(eSize);
            toggle.displayOnToggleState(sp, "renderMode", true);

            int dColor = isBoss ? 0x9333ea : 0xdc2626;
            Polygon dbg = graphic.createPolygon()
                .addPoint(0, -dr).addPoint(dr, 0).addPoint(0, dr).addPoint(-dr, 0)
                .setFillColor(dColor).setLineColor(0xffffff).setLineWidth(2);
            toggle.displayOnToggleState(dbg, "renderMode", false);

            Text badge = graphic.createText("E" + e.id)
                .setX(0).setY(eSize / 2 + 7).setAnchor(0.5)
                .setFontFamily("Lato").setFontSize(15).setFontWeight(Text.FontWeight.BOLDER)
                .setFillColor(0xfca5a5).setStrokeColor(0x000000).setStrokeThickness(3);
            toggle.displayOnToggleState(badge, "renderMode", false);
            enemyBadgeTexts.add(badge);

            Group g = graphic.createGroup(sp, dbg, badge).setZIndex(10);
            enemyGroups.add(g);
            entityCount += 4;
        }
    }

    private void createRiverBar(RaidState state) {
        graphic.createRectangle()
            .setX(MAP_X).setY(RIVER_Y).setWidth(MAP_W).setHeight(196)
            .setFillColor(0x0f172a).setFillAlpha(0.90)
            .setLineColor(0x475569).setLineWidth(2)
            .setZIndex(2);
        entityCount++;

        graphic.createText("BOOK OF SKELOS — RUNIC RIVER (COST 1.." + state.allTiles.size() + ", MAX 2)")
            .setX(MAP_X + 18).setY(RIVER_Y + 22).setAnchorY(0.5)
            .setFontFamily("Lato").setFontSize(20).setFontWeight(Text.FontWeight.BOLD)
            .setFillColor(0xfbbf24)
            .setZIndex(4);
        entityCount++;

        int slotW = (MAP_W - 28) / state.allTiles.size();
        int cardW = slotW - 10;
        for (RiverTile tile : state.allTiles) {
            Sprite tilePortrait = graphic.createSprite()
                .setImage(cardPortraitFor(tile.sprite, tile.unitType))
                .setX(3).setY(3)
                .setBaseWidth(cardW - 6).setBaseHeight(130);

            Rectangle rect = graphic.createRectangle()
                .setX(0).setY(0).setWidth(cardW).setHeight(136)
                .setFillColor(0x1e293b).setFillAlpha(0.20)
                .setLineColor(0x94a3b8).setLineWidth(3);
            riverTileRects.add(rect);

            Text label = graphic.createText(tile.unitType)
                .setX(cardW / 2).setY(102).setAnchor(0.5)
                .setFontFamily("Lato").setFontSize(14).setFontWeight(Text.FontWeight.BOLDER)
                .setFillColor(0xffffff).setStrokeColor(0x000000).setStrokeThickness(3);
            riverTileTexts.add(label);

            Group tg = graphic.createGroup(tilePortrait, rect, label)
                .setY(RIVER_Y + 46).setZIndex(6);
            riverTileGroups.add(tg);
            entityCount += 4;
        }
    }

    private void createFxSprites() {
        int fxSize = (int) Math.round(unitSize * 1.35);
        fxSlash = graphic.createSprite().setImage("fx_slash.png").setAnchor(0.5)
            .setBaseWidth(fxSize).setBaseHeight(fxSize).setVisible(false).setZIndex(18);
        fxBolt = graphic.createSprite().setImage("fx_fireball.png").setAnchor(0.5)
            .setBaseWidth(fxSize).setBaseHeight(fxSize).setVisible(false).setZIndex(18);
        fxHeal = graphic.createSprite().setImage("fx_heal.png").setAnchor(0.5)
            .setBaseWidth(fxSize).setBaseHeight(fxSize).setVisible(false).setZIndex(18);
        entityCount += 3;

        int ringRadius = Math.max(24, unitSize / 2 + 6);
        for (int i = 0; i < MAX_COMBAT_FX; i++) {
            attackLines[i] = graphic.createLine()
                .setLineWidth(5).setLineColor(0xf87171)
                .setVisible(false).setZIndex(16);
            hitRings[i] = graphic.createCircle()
                .setRadius(ringRadius)
                .setFillColor(0xef4444).setFillAlpha(0.28)
                .setLineColor(0xfbbf24).setLineWidth(4)
                .setVisible(false).setZIndex(17);
            dmgPopups[i] = graphic.createText("")
                .setAnchor(0.5)
                .setFontFamily("Lato").setFontSize(22).setFontWeight(Text.FontWeight.BOLDER)
                .setFillColor(0xfef08a).setStrokeColor(0x000000).setStrokeThickness(4)
                .setVisible(false).setZIndex(19);
            entityCount += 3;
        }

        endBannerRect = graphic.createRectangle()
            .setX(-380).setY(-95).setWidth(760).setHeight(190)
            .setFillColor(0x0f172a).setFillAlpha(0.94)
            .setLineColor(0xfacc15).setLineWidth(4);
        endTitleText = graphic.createText("VICTORY")
            .setX(0).setY(-36).setAnchor(0.5)
            .setFontFamily("Lato").setFontSize(46).setFontWeight(Text.FontWeight.BOLDER)
            .setFillColor(0x86efac).setStrokeColor(0x000000).setStrokeThickness(5);
        endReasonText = graphic.createText("")
            .setX(0).setY(34).setAnchor(0.5)
            .setFontFamily("Lato").setFontSize(22).setFontWeight(Text.FontWeight.BOLD)
            .setFillColor(0xf8fafc).setStrokeColor(0x000000).setStrokeThickness(3);
        endBannerGroup = graphic.createGroup(endBannerRect, endTitleText, endReasonText)
            .setX(MAP_X + MAP_W / 2).setY(MAP_Y + MAP_H / 2)
            .setZIndex(25).setVisible(false);
        entityCount += 4;
    }

    /**
     * Displays the end-of-game Victory or Defeat banner centered over the battlemap.
     */
    public void showEndBanner(boolean victory, String reason) {
        endBannerRect.setLineColor(victory ? 0x22c55e : 0xef4444)
            .setFillColor(victory ? 0x052e16 : 0x450a0a);
        endTitleText.setText(victory ? "VICTORY" : "DEFEAT")
            .setFillColor(victory ? 0x86efac : 0xfca5a5);
        String msg = (reason == null) ? "" : reason.trim();
        if (msg.length() > 68) {
            msg = msg.substring(0, 65) + "...";
        }
        endReasonText.setText(msg);
        endBannerGroup.setVisible(true);
    }

    /**
     * Synchronizes all entities with current RaidState and commits animated hit/death sub-frames.
     */
    public void refreshState(boolean midTurnCommit, boolean animateFx) {
        RaidState state = engine.getState();

        turnText.setText("ROUND " + state.round + " / " + state.maxRounds);
        String capStr = switch (state.captiveState) {
            case GameConstants.CAPTIVE_HIDDEN -> "HIDDEN";
            case GameConstants.CAPTIVE_DROPPED -> "DROPPED@" + state.captiveZone;
            case GameConstants.CAPTIVE_CARRIED -> "CARRIED(H" + state.captiveZone + ")";
            default -> "ESCAPED";
        };
        objectiveText.setText("CAPTIVE: " + capStr + " | BOSS: " + (engine.isBossAlive() ? "ALIVE" : "SLAIN"));
        int liveScore = (viewerRole == GameConstants.ROLE_HEROES)
            ? engine.computeHeroesScore()
            : engine.computeOverlordScore();
        scoreText.setText("SCORE: " + liveScore);

        refreshHeroCards(state);
        refreshOverlordPanel(state);
        refreshZonesAndProps(state);
        refreshTokensOnMap(state, animateFx);
        refreshCaptiveMarker(state);
        refreshRiverCards(state);

        boolean hasKill = animateFx && hasNewlyKilled(state);
        boolean hasEvents = animateFx && (!state.fxQueue.isEmpty() || hasKill);
        List<Group> hitTargets = new ArrayList<>();
        List<Boolean> hitTargetsAlive = new ArrayList<>();

        if (hasEvents) {
            List<EventFx> attackEvents = selectAttackEvents(state.fxQueue);
            triggerFxStep(state, state.fxQueue, attackEvents);
            for (EventFx ev : attackEvents) {
                if (ev.targetType != 0) {
                    Group tg = resolveUnitGroup(ev.targetType, ev.targetId);
                    if (tg != null && !hitTargets.contains(tg)) {
                        hitTargets.add(tg);
                        hitTargetsAlive.add(isUnitAlive(state, ev.targetType, ev.targetId));
                        tg.setScale(1.18, Curve.EASE_OUT).setAlpha(0.70, Curve.EASE_OUT);
                    }
                }
            }
            graphic.commitWorldState(midTurnCommit ? 0.45 : 0.72);

            for (int i = 0; i < hitTargets.size(); i++) {
                if (hitTargetsAlive.get(i)) {
                    hitTargets.get(i).setScale(1.0, Curve.EASE_IN_AND_OUT).setAlpha(1.0, Curve.EASE_IN_AND_OUT);
                }
            }
            for (Hero h : state.heroes) {
                if (!h.alive && prevHeroAlive[h.id]) {
                    heroGroups.get(h.id)
                        .setScale(0.15, Curve.EASE_IN)
                        .setAlpha(0.0, Curve.EASE_IN)
                        .setRotation(0.8, Curve.EASE_IN);
                }
            }
            for (Enemy e : state.enemies) {
                if (!e.alive && prevEnemyAlive[e.id]) {
                    enemyGroups.get(e.id)
                        .setScale(0.15, Curve.EASE_IN)
                        .setAlpha(0.0, Curve.EASE_IN)
                        .setRotation(0.8, Curve.EASE_IN);
                }
            }
            hideAllCombatFx();
            graphic.commitWorldState(midTurnCommit ? 0.55 : 0.96);
            for (Hero h : state.heroes) {
                if (!h.alive) heroGroups.get(h.id).setVisible(false);
            }
            for (Enemy e : state.enemies) {
                if (!e.alive) enemyGroups.get(e.id).setVisible(false);
            }
        } else {
            hideAllCombatFx();
            if (midTurnCommit) {
                graphic.commitWorldState(0.5);
            }
        }

        for (Hero h : state.heroes) prevHeroAlive[h.id] = h.alive;
        for (Enemy e : state.enemies) prevEnemyAlive[e.id] = e.alive;
    }

    private boolean hasNewlyKilled(RaidState state) {
        for (Hero h : state.heroes) {
            if (!h.alive && prevHeroAlive[h.id]) return true;
        }
        for (Enemy e : state.enemies) {
            if (!e.alive && prevEnemyAlive[e.id]) return true;
        }
        return false;
    }

    private List<EventFx> selectAttackEvents(List<EventFx> queue) {
        List<EventFx> selected = new ArrayList<>();
        for (EventFx fx : queue) {
            if (fx.attackerType != 0 && fx.targetType != 0 && fx.killed && selected.size() < MAX_COMBAT_FX) {
                selected.add(fx);
            }
        }
        for (EventFx fx : queue) {
            if (fx.attackerType != 0 && fx.targetType != 0 && !fx.killed && selected.size() < MAX_COMBAT_FX) {
                selected.add(fx);
            }
        }
        return selected;
    }

    private void hideAllCombatFx() {
        fxSlash.setVisible(false);
        fxBolt.setVisible(false);
        fxHeal.setVisible(false);
        for (int i = 0; i < MAX_COMBAT_FX; i++) {
            attackLines[i].setVisible(false);
            hitRings[i].setVisible(false);
            dmgPopups[i].setVisible(false);
        }
    }

    private void triggerFxStep(RaidState state, List<EventFx> queue, List<EventFx> attackEvents) {
        hideAllCombatFx();

        // Display representative action icons (slash, bolt, heal) snapped immediately onto their targets
        EventFx slash = null;
        EventFx bolt = null;
        EventFx heal = null;
        for (EventFx fx : queue) {
            if ("SLASH".equals(fx.kind)) slash = fx;
            if ("FIREBALL".equals(fx.kind)) bolt = fx;
            if ("HEAL".equals(fx.kind)) heal = fx;
        }
        placeFxIcon(fxSlash, slash, state);
        placeFxIcon(fxBolt, bolt, state);
        placeFxIcon(fxHeal, heal, state);

        // Display simultaneous attacker-to-target lines, hit rings, and damage popups for up to MAX_COMBAT_FX attacks
        for (int i = 0; i < attackEvents.size() && i < MAX_COMBAT_FX; i++) {
            EventFx ev = attackEvents.get(i);
            int[] tp = resolvePoint(state, ev.targetType, ev.targetId, ev.toZone);
            int[] ap = resolvePoint(state, ev.attackerType, ev.attackerId, ev.fromZone);

            if (ap[0] != tp[0] || ap[1] != tp[1]) {
                attackLines[i]
                    .setLineColor(ev.attackerType == 1 ? 0x60a5fa : 0xef4444)
                    .setX(ap[0], Curve.IMMEDIATE).setY(ap[1], Curve.IMMEDIATE)
                    .setX2(tp[0], Curve.IMMEDIATE).setY2(tp[1], Curve.IMMEDIATE)
                    .setVisible(true);
            }
            hitRings[i]
                .setLineColor(ev.killed ? 0xfacc15 : 0xfbbf24)
                .setFillColor(ev.attackerType == 1 ? 0x3b82f6 : 0xef4444)
                .setX(tp[0], Curve.IMMEDIATE).setY(tp[1], Curve.IMMEDIATE)
                .setVisible(true);

            String dmgStr = ev.killed
                ? ("-" + ev.damage + " KO!")
                : (ev.damage > 0 ? "-" + ev.damage : "BLOCKED");
            dmgPopups[i]
                .setText(dmgStr)
                .setFillColor(ev.killed ? 0xfef08a : (ev.damage > 0 ? 0xfca5a5 : 0xcbd5e1))
                .setX(tp[0], Curve.IMMEDIATE)
                .setY(tp[1] - unitSize / 2 - 14, Curve.IMMEDIATE)
                .setVisible(true);
        }
    }

    private void placeFxIcon(Sprite sp, EventFx fx, RaidState state) {
        if (fx == null) {
            sp.setVisible(false);
            return;
        }
        int[] pt = resolvePoint(state, fx.targetType, fx.targetId, fx.toZone);
        sp.setX(pt[0], Curve.IMMEDIATE).setY(pt[1], Curve.IMMEDIATE).setVisible(true);
    }

    private int[] resolvePoint(RaidState state, int unitKind, int unitId, int fallbackZone) {
        if (unitKind == 1 && unitId >= 0 && unitId < heroX.length) {
            return new int[]{heroX[unitId], heroY[unitId]};
        }
        if (unitKind == 2 && unitId >= 0 && unitId < enemyX.length) {
            return new int[]{enemyX[unitId], enemyY[unitId]};
        }
        Zone z = state.zones.get(fallbackZone);
        return new int[]{zoneCenterX(state, z.gx), zoneCenterY(state, z.gy)};
    }

    private Group resolveUnitGroup(int unitKind, int unitId) {
        if (unitKind == 1 && unitId >= 0 && unitId < heroGroups.size()) return heroGroups.get(unitId);
        if (unitKind == 2 && unitId >= 0 && unitId < enemyGroups.size()) return enemyGroups.get(unitId);
        return null;
    }

    private boolean isUnitAlive(RaidState state, int unitKind, int unitId) {
        if (unitKind == 1 && unitId >= 0 && unitId < state.heroes.size()) return state.heroes.get(unitId).alive;
        if (unitKind == 2 && unitId >= 0 && unitId < state.enemies.size()) return state.enemies.get(unitId).alive;
        return false;
    }

    private void refreshHeroCards(RaidState state) {
        for (int i = 0; i < state.heroes.size(); i++) {
            Hero h = state.heroes.get(i);
            Rectangle card = heroCards.get(i);
            card.setFillColor(h.alive ? 0x0f172a : 0x450a0a)
                .setFillAlpha(h.alive ? 0.12 : 0.62)
                .setLineColor(h.carryingCaptive ? 0xfacc15 : (h.alive ? 0x60a5fa : 0xef4444));
            String stanceStr = h.alive ? (h.stance == GameConstants.STANCE_REST ? "REST" : "ACTIVE") : "DEAD";
            heroTitles.get(i).setText(String.format("H%d %s (%s)\nZone %d | %s",
                h.id, h.archetype, stanceStr, h.zone, h.skill));
            int effMove = Math.max(0, h.freeMove - h.encumbrancePenalty());
            heroStatsRow1.get(i).setText(String.format("%-11d%-11d%s",
                h.reserve, h.fatigue, h.wounds + "/" + h.totalGems));
            heroStatsRow2.get(i).setText(String.format("%-11d%-11d%s",
                h.armor, effMove, h.exertMelee + "/" + h.exertRanged));
            heroCaptiveBadges.get(i).setVisible(h.carryingCaptive);

            StringBuilder invStr = new StringBuilder();
            for (int k = 0; k < h.inventory.size(); k++) {
                if (k > 0) invStr.append(", ");
                invStr.append(GameConstants.itemShortTag(h.inventory.get(k)));
            }
            String invDisplay = invStr.length() > 0 ? invStr.toString() : "EMPTY";
            if (invDisplay.length() > 18) invDisplay = invDisplay.substring(0, 16) + "..";
            int penalty = h.encumbrancePenalty();
            heroGearTexts.get(i)
                .setText(String.format("INV: %s [W:%d/%d]", invDisplay, h.carryWeight(), h.maxCarryWeight))
                .setFillColor(penalty >= 2 ? 0xf87171 : (penalty == 1 ? 0xfb923c : 0xfacc15))
                .setVisible(true);

            tooltips.setTooltipText(heroHudSprites.get(i), String.format(
                "Hero H%d (%s) Icon Legend:%nBlue Gem: Reserve (%d) | Amber Gem: Fatigue (%d) | Blood Drop: Wounds (%d/%d)%nShield: Armor (%d) | Winged Boot: FreeMove %d (Base %d, Encumbrance -%d) | Swords: Exert M/R (%d/%d)%nInventory [%d/%d wt]: %s",
                h.id, h.archetype, h.reserve, h.fatigue, h.wounds, h.totalGems,
                h.armor, effMove, h.freeMove, penalty, h.exertMelee, h.exertRanged,
                h.carryWeight(), h.maxCarryWeight, invStr.length() > 0 ? invStr.toString() : "Empty"));
        }
    }

    private void refreshOverlordPanel(RaidState state) {
        Enemy boss = engine.getEnemyById(state.bossEnemyId);
        int bossHp = (boss != null && boss.alive) ? boss.hp : 0;
        int bossMaxHp = (boss != null) ? boss.maxHp : 0;
        overlordStatsRow1.setText(String.format("%-11d%-11d%s",
            state.overlordReserve, state.overlordFatigue, "+" + state.recoverRate));
        overlordStatsRow2.setText(String.format("%-11s%-11d%s",
            state.activationsUsed + "/2", state.reinforcePointsLeft, bossHp + "/" + bossMaxHp));
        overlordWoundsText.setText("Hero Wounds Inflicted: " + state.totalHeroWoundsInflicted);
        tooltips.setTooltipText(overlordHudSprite, String.format(
            "Overlord Book of Skelos Icon Legend:%nRed Gem: Reserve (%d) | Amber Gem: Fatigue (%d) | Emerald Arrow: Recovery/Turn (+%d)%nLightning Bolt: Activations (%d/2) | Arcane Star: Reinforce Pts (%d) | Crown: Boss HP (%d/%d)",
            state.overlordReserve, state.overlordFatigue, state.recoverRate,
            state.activationsUsed, state.reinforcePointsLeft, bossHp, bossMaxHp));

        String note = viewerRole == GameConstants.ROLE_HEROES ? state.lastHeroMsg : state.lastOverlordMsg;
        if (note == null) {
            note = "";
        }
        battleLogText.setText(note.length() > 28 ? note.substring(0, 28) : note);

        for (int r = 0; r < turnTrackRects.size(); r++) {
            int roundNum = r + 1;
            Rectangle rect = turnTrackRects.get(r);
            Text txt = turnTrackTexts.get(r);
            if (roundNum < state.round) {
                rect.setFillColor(0x1e293b).setLineColor(0x475569).setLineWidth(2);
                txt.setFillColor(0x64748b);
            } else if (roundNum == state.round) {
                rect.setFillColor(0x991b1b).setLineColor(0xfacc15).setLineWidth(3);
                txt.setFillColor(0xfef08a);
            } else {
                rect.setFillColor(0x0f172a)
                    .setLineColor(roundNum == state.maxRounds ? 0xd97706 : 0x7f1d1d)
                    .setLineWidth(roundNum == state.maxRounds ? 3 : 2);
                txt.setFillColor(roundNum == state.maxRounds ? 0xfbbf24 : 0xfca5a5);
            }
        }
    }

    private void refreshZonesAndProps(RaidState state) {
        for (Zone z : state.zones) {
            zoneLabels.get(z.id).setText(buildZoneTag(z));
            tooltips.setTooltipText(zoneGroups.get(z.id),
                String.format("Zone %d — %s (%d,%d)\nOccupancy: %d/%d\nNeighbors: %s\nEnemies: %d | Heroes: %d",
                    z.id, zoneTypeName(z), z.gx, z.gy,
                    engine.countAllLivingModelsInZone(z.id), GameConstants.getZoneCapacity(z.type),
                    z.neighbors, engine.countActiveEnemiesInZone(z.id), engine.countAliveHeroesInZone(z.id)));
            Sprite hm = hutMarkerSprites.get(z.id);
            if (hm != null) {
                hm.setAlpha(z.hutSearched ? 0.20 : 1.0);
            }
            Sprite cm = chestMarkerSprites.get(z.id);
            if (cm != null) {
                cm.setImage(z.hasChest ? "chest_closed.png" : "chest_open.png");
            }
        }

        int gIdx = 0;
        for (Zone z : state.zones) {
            if (z.groundItem != GameConstants.ITEM_NONE && gIdx < MAX_GROUND_MARKERS) {
                String label = GameConstants.itemShortTag(z.groundItem);
                groundItemTexts[gIdx].setText(label);
                groundItemGroups[gIdx]
                    .setX(zoneCenterX(state, z.gx) + cellW / 5, Curve.IMMEDIATE)
                    .setY(zoneCenterY(state, z.gy) + cellH / 4, Curve.IMMEDIATE)
                    .setVisible(true);
                tooltips.setTooltipText(groundItemGroups[gIdx],
                    "Dropped Gear: " + GameConstants.itemDisplayName(z.groundItem) + " (use MANIP to pick up)");
                gIdx++;
            }
        }
        for (int i = gIdx; i < MAX_GROUND_MARKERS; i++) {
            groundItemGroups[i].setVisible(false);
        }
    }

    private void refreshCaptiveMarker(RaidState state) {
        if (state.captiveState == GameConstants.CAPTIVE_DROPPED && state.captiveZone >= 0) {
            Zone z = state.zones.get(state.captiveZone);
            captiveGroup
                .setX(zoneCenterX(state, z.gx) - cellW / 4, Curve.EASE_IN_AND_OUT)
                .setY(zoneCenterY(state, z.gy), Curve.EASE_IN_AND_OUT)
                .setVisible(true);
        } else if (state.captiveState == GameConstants.CAPTIVE_CARRIED && state.captiveZone >= 0) {
            Hero carrier = engine.getHeroById(state.captiveZone);
            if (carrier != null && carrier.alive && carrier.id >= 0 && carrier.id < heroX.length) {
                captiveGroup
                    .setX(heroX[carrier.id] + unitSize / 3, Curve.EASE_IN_AND_OUT)
                    .setY(heroY[carrier.id] - unitSize / 3, Curve.EASE_IN_AND_OUT)
                    .setVisible(true);
            } else {
                captiveGroup.setVisible(false);
            }
        } else if (state.captiveState == GameConstants.CAPTIVE_ESCAPED && state.exitZone >= 0) {
            Zone exitZ = state.zones.get(state.exitZone);
            captiveGroup
                .setX(zoneCenterX(state, exitZ.gx) + cellW / 5, Curve.EASE_IN_AND_OUT)
                .setY(zoneCenterY(state, exitZ.gy), Curve.EASE_IN_AND_OUT)
                .setVisible(true);
        } else {
            captiveGroup.setVisible(false);
        }
    }

    private void refreshTokensOnMap(RaidState state, boolean keepNewlyDead) {
        // Unified non-overlapping 2x3 grid per zone shared across all Heroes & Enemies
        Map<Integer, Integer> zoneSlotCounts = new HashMap<>();
        int stepX = (cellW - 24) / 3;
        int rowOffset = Math.max(24, (cellH - 24) / 4);

        for (Hero h : state.heroes) {
            Group g = heroGroups.get(h.id);
            boolean justDied = !h.alive && prevHeroAlive[h.id];
            if (!h.alive && !(keepNewlyDead && justDied)) {
                g.setVisible(false);
                continue;
            }
            int slot = zoneSlotCounts.getOrDefault(h.zone, 0);
            zoneSlotCounts.put(h.zone, slot + 1);
            Zone z = state.zones.get(h.zone);
            int col = slot % 3;
            int row = (slot / 3) % 2;
            int ox = (col - 1) * stepX;
            int oy = (row == 0) ? -rowOffset : rowOffset;
            int tx = zoneCenterX(state, z.gx) + ox;
            int ty = zoneCenterY(state, z.gy) + oy;
            heroX[h.id] = tx;
            heroY[h.id] = ty;
            g.setX(tx, Curve.EASE_IN_AND_OUT)
                .setY(ty, Curve.EASE_IN_AND_OUT)
                .setScale(1.0).setRotation(0.0).setAlpha(1.0)
                .setVisible(true);
            heroBadgeTexts.get(h.id).setText("H" + h.id + "(" + h.reserve + "/" + h.remainingGems() + ")");
            tooltips.setTooltipText(g, String.format("Hero %d (%s) Zone %d\nReserve %d | Fatigue %d | Wounds %d",
                h.id, h.archetype, h.zone, h.reserve, h.fatigue, h.wounds));
        }

        for (Enemy e : state.enemies) {
            Group g = enemyGroups.get(e.id);
            boolean justDied = !e.alive && prevEnemyAlive[e.id];
            if (!e.alive && !(keepNewlyDead && justDied)) {
                g.setVisible(false);
                continue;
            }
            int slot = zoneSlotCounts.getOrDefault(e.zone, 0);
            zoneSlotCounts.put(e.zone, slot + 1);
            Zone z = state.zones.get(e.zone);
            int col = slot % 3;
            int row = (slot / 3) % 2;
            int ox = (col - 1) * stepX;
            int oy = (row == 0) ? -rowOffset : rowOffset;
            int tx = zoneCenterX(state, z.gx) + ox;
            int ty = zoneCenterY(state, z.gy) + oy;
            enemyX[e.id] = tx;
            enemyY[e.id] = ty;
            g.setX(tx, Curve.EASE_IN_AND_OUT)
                .setY(ty, Curve.EASE_IN_AND_OUT)
                .setScale(1.0).setRotation(0.0)
                .setAlpha(e.slumbering ? 0.45 : 1.0)
                .setVisible(true);
            String shortTag = "BOSS".equals(e.unitType) ? "BOSS" : e.unitType.substring(0, 2);
            enemyBadgeTexts.get(e.id).setText(shortTag + e.id + "(" + e.hp + ")");
            tooltips.setTooltipText(g, String.format("Enemy %d (%s, Tile %d)\nZone %d | HP %d/%d | Armor %d | Atk %d (Rng %d)",
                e.id, e.unitType, e.tileId, e.zone, e.hp, e.maxHp, e.armor, e.attackPower, e.attackRange));
        }
    }

    private void refreshRiverCards(RaidState state) {
        int slotW = (MAP_W - 28) / state.allTiles.size();
        for (int idx = 0; idx < state.riverOrder.size(); idx++) {
            int tileId = state.riverOrder.get(idx);
            RiverTile tile = engine.getTileById(tileId);
            int x = MAP_X + 18 + idx * slotW;

            riverTileGroups.get(tileId)
                .setX(x, Curve.EASE_IN_AND_OUT)
                .setVisible(true);

            int fillColor = tile.state == GameConstants.TILE_DEAD ? 0x1e293b
                : (tile.state == GameConstants.TILE_SLUMBERING ? 0x312e81 : 0x0f172a);
            double fillAlpha = tile.state == GameConstants.TILE_DEAD ? 0.68
                : (tile.state == GameConstants.TILE_SLUMBERING ? 0.52 : 0.16);
            int borderColor = "BOSS".equals(tile.unitType) ? 0xc084fc
                : ("EVENT".equals(tile.unitType) ? 0xfbbf24 : 0xef4444);
            riverTileRects.get(tileId).setFillColor(fillColor).setFillAlpha(fillAlpha).setLineColor(borderColor);

            String aliveStr = tile.maxModels > 0
                ? (engine.countAliveModelsOnTile(tileId) + "/" + tile.maxModels)
                : ("+" + state.reinforcePower + " RNF");
            String stateTag = tile.state == GameConstants.TILE_DEAD ? "BLOOD(D2)"
                : (tile.state == GameConstants.TILE_SLUMBERING ? "SLEEP" : "COST " + (idx + 1));
            riverTileTexts.get(tileId).setText(String.format("T%d %s\n%s\n%s",
                tileId, tile.unitType, stateTag, aliveStr));
            tooltips.setTooltipText(riverTileGroups.get(tileId),
                String.format("River Tile %d (%s)\nSlot Cost: %d | Reinforce Cost: %d | State: %s",
                    tileId, tile.unitType, idx + 1, tile.reinforceCost, stateTag));
        }
        for (RiverTile tile : state.allTiles) {
            if (tile.dredged) {
                riverTileGroups.get(tile.id).setVisible(false);
            }
        }
    }

    private int zoneCenterX(RaidState state, int gx) {
        int left = MAP_X + (MAP_W - state.cols * cellW) / 2;
        return left + gx * cellW + cellW / 2;
    }

    private int zoneCenterY(RaidState state, int gy) {
        int top = MAP_Y + (MAP_H - state.rows * cellH) / 2;
        return top + gy * cellH + cellH / 2;
    }

    private static int zoneBaseColor(int type) {
        return switch (type) {
            case GameConstants.ZONE_EXIT -> 0x1e3a8a;
            case GameConstants.ZONE_SANCTUM -> 0x581c87;
            case GameConstants.ZONE_HUT -> 0x78350f;
            case GameConstants.ZONE_REINFORCEMENT -> 0x7f1d1d;
            default -> 0x1f2937;
        };
    }

    private static String cardPortraitFor(String tokenSprite, String unitType) {
        if ("EVENT".equals(unitType)) return "card_event.jpg";
        if (tokenSprite != null && tokenSprite.startsWith("token_") && tokenSprite.endsWith(".png")) {
            return "card_" + tokenSprite.substring(6, tokenSprite.length() - 4) + ".jpg";
        }
        return "card_guard.jpg";
    }

    private static String zoneTypeName(Zone z) {
        return switch (z.type) {
            case GameConstants.ZONE_EXIT -> "Exit (Extraction)";
            case GameConstants.ZONE_SANCTUM -> "Sanctum (Boss Lair)";
            case GameConstants.ZONE_HUT -> z.hutSearched ? "Hut (Searched)" : "Hut (Unsearched)";
            case GameConstants.ZONE_REINFORCEMENT -> "Reinforcement (Spawn)";
            default -> "Courtyard";
        };
    }

    private static String buildZoneTag(Zone z) {
        return switch (z.type) {
            case GameConstants.ZONE_EXIT -> "z" + z.id + " EXIT";
            case GameConstants.ZONE_SANCTUM -> "z" + z.id + " SANCTUM";
            case GameConstants.ZONE_HUT -> "z" + z.id + (z.hutSearched ? " HUT(ok)" : " HUT?");
            case GameConstants.ZONE_REINFORCEMENT -> "z" + z.id + " REINF";
            default -> "z" + z.id;
        };
    }
}
