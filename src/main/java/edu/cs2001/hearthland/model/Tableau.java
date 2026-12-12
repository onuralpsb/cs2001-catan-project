package edu.cs2001.hearthland.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The cards a player has built: a row of roads, settlement sites (stacks) and knights.
 * Mutable collections are never exposed directly.
 */
public final class Tableau {

    private final List<Road> roads = new ArrayList<>();
    private final List<SettlementSite> sites = new ArrayList<>();
    private final List<Knight> knights = new ArrayList<>();

    public List<Road> getRoads() {
        return Collections.unmodifiableList(roads);
    }

    public List<SettlementSite> getSites() {
        return Collections.unmodifiableList(sites);
    }

    public List<Knight> getKnights() {
        return Collections.unmodifiableList(knights);
    }

    public int getRoadCount() {
        return roads.size();
    }

    public int getKnightCount() {
        return knights.size();
    }

    void addRoad(Road road) {
        roads.add(Objects.requireNonNull(road));
    }

    void addKnight(Knight knight) {
        knights.add(Objects.requireNonNull(knight));
    }

    void addSettlement(Settlement settlement) {
        sites.add(new SettlementSite(settlement));
    }

    void upgradeSite(String siteId, BuildingCard card) {
        SettlementSite site = findSite(siteId);
        if (site == null) {
            throw new IllegalArgumentException("No site with id " + siteId);
        }
        site.stackOnTop(card);
    }

    public SettlementSite findSite(String siteId) {
        for (SettlementSite s : sites) {
            if (s.getId().equals(siteId)) {
                return s;
            }
        }
        return null;
    }

    /** All cards that are not covered: roads, top card of every site and knights. */
    public List<BuildingCard> getVisibleCards() {
        List<BuildingCard> visible = new ArrayList<>(roads);
        for (SettlementSite s : sites) {
            visible.add(s.getTop());
        }
        visible.addAll(knights);
        return visible;
    }

    /** Every card in the tableau including covered ones. */
    public List<BuildingCard> getAllCards() {
        List<BuildingCard> all = new ArrayList<>(roads);
        for (SettlementSite s : sites) {
            all.addAll(s.getStack());
        }
        all.addAll(knights);
        return all;
    }

    /** Number of sites whose visible card is of the given type. */
    public int countVisible(BuildingType type) {
        int n = 0;
        for (BuildingCard c : getVisibleCards()) {
            if (c.getType() == type) {
                n++;
            }
        }
        return n;
    }

    /** Victory points of visible buildings (polymorphic call on each card). */
    public int getBuildingPoints() {
        int vp = 0;
        for (BuildingCard c : getVisibleCards()) {
            vp += c.getVictoryPoints();
        }
        return vp;
    }

    /** Extra resources in the owner's production phase (polymorphic). */
    public int getProductionBonus() {
        int bonus = 0;
        for (BuildingCard c : getVisibleCards()) {
            bonus += c.getProductionBonus();
        }
        return bonus;
    }

    /** Sum of hand-limit bonuses of visible cards (polymorphic). */
    public int getHandLimitBonus() {
        int bonus = 0;
        for (BuildingCard c : getVisibleCards()) {
            bonus += c.getHandLimitBonus();
        }
        return bonus;
    }
}
