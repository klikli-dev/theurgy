// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-side store of the active wire pulse paths sent by the server, per resource type. Paths that are no longer sent
 * fade out smoothly; a new transfer of the same flow restarts the pulse timer via the server-provided start tick.
 */
public final class WirePulseManager {

    private static final WirePulseManager INSTANCE = new WirePulseManager();
    private static final int FADE_TICKS = 14;

    private final Map<PulseKey, Entry> entries = new LinkedHashMap<>();
    private ClientLevel level;

    private WirePulseManager() {
    }

    public static WirePulseManager get() {
        return INSTANCE;
    }

    public void accept(List<WirePulsePath> paths) {
        ClientLevel clientLevel = Minecraft.getInstance().level;
        if (clientLevel == null) {
            return;
        }
        if (this.level != clientLevel) {
            this.entries.clear();
            this.level = clientLevel;
        }
        long now = clientLevel.getGameTime();
        for (Entry entry : this.entries.values()) {
            entry.wasPresent = entry.present;
            entry.present = false;
        }
        for (WirePulsePath path : paths) {
            if (path.nodes().size() < 2) {
                continue;
            }
            PulseKey key = new PulseKey(path.nodes(), path.resource());
            Entry entry = this.entries.get(key);
            if (entry == null) {
                entry = new Entry(path.nodes(), path.resource(), now);
                this.entries.put(key, entry);
            } else if (!entry.wasPresent || entry.startTick != path.startTick()) {
                entry.pulseStart = now;
            }
            entry.startTick = path.startTick();
            entry.lastSeen = now;
            entry.present = true;
        }
    }

    public List<ActivePath> activePaths(ClientLevel clientLevel, float partialTick) {
        if (this.level != clientLevel) {
            this.entries.clear();
            this.level = clientLevel;
            return List.of();
        }
        long now = clientLevel.getGameTime();
        List<ActivePath> result = new ArrayList<>(this.entries.size());
        Iterator<Entry> iterator = this.entries.values().iterator();
        while (iterator.hasNext()) {
            Entry entry = iterator.next();
            float age = now - entry.lastSeen + partialTick;
            float fade = entry.present ? 1.0F : Mth.clamp(1.0F - age / (float) FADE_TICKS, 0.0F, 1.0F);
            if (fade <= 0.001F) {
                iterator.remove();
                continue;
            }
            float pulseAge = now - entry.pulseStart + partialTick;
            result.add(new ActivePath(entry.nodes, entry.resource, fade, pulseAge));
        }
        return result;
    }

    public void clear() {
        this.entries.clear();
        this.level = null;
    }

    public record ActivePath(List<BlockPos> nodes, LogisticsResourceType resource, float fade, float pulseAge) {
    }

    private record PulseKey(List<BlockPos> nodes, LogisticsResourceType resource) {
    }

    private static final class Entry {
        private final List<BlockPos> nodes;
        private final LogisticsResourceType resource;
        private long lastSeen;
        private long pulseStart;
        private long startTick;
        private boolean present;
        private boolean wasPresent;

        private Entry(List<BlockPos> nodes, LogisticsResourceType resource, long now) {
            this.nodes = List.copyOf(nodes);
            this.resource = resource;
            this.lastSeen = now;
            this.pulseStart = now;
            this.startTick = 0L;
            this.present = true;
        }
    }
}
