// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.hud;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * Lays out and draws a panel of {@link ApparatusInfoRow rows} on a translucent background, modeled after Principia Magica's InfoPanel.
 */
public final class ApparatusInfoPanel {

    public static final int PADDING = 3;
    public static final int EDGE_MARGIN = 4;
    private static final int LINE_HEIGHT = 9;
    private static final int ICON_SIZE = 16;
    private static final int ICON_GAP = 3;
    private static final int MARKER_SIZE = 4;
    private static final int MARKER_GAP = 4;
    private static final int BAR_GAP = 2;
    private static final int BAR_HEIGHT = 3;
    private static final int BAR_WIDTH = 60;
    private static final int MIN_TEXT_WIDTH = 24;
    private static final int BACKGROUND_COLOR = 0xA0000000;
    private static final int BAR_TRACK_COLOR = 0xFF303030;

    private ApparatusInfoPanel() {
    }

    public static final class Layout {

        private final Font font;
        private final List<RowLayout> rows;
        private final int width;
        private final int height;

        private Layout(Font font, List<RowLayout> rows, int width, int height) {
            this.font = font;
            this.rows = rows;
            this.width = width;
            this.height = height;
        }

        public int width() {
            return this.width;
        }

        public int height() {
            return this.height;
        }

        public void draw(GuiGraphicsExtractor graphics, int x, int y) {
            if (this.height == 0) {
                return;
            }
            graphics.fill(x, y, x + this.width, y + this.height, BACKGROUND_COLOR);

            int rowY = y + PADDING;
            for (RowLayout layout : this.rows) {
                ApparatusInfoRow row = layout.row();
                int cursor = x + PADDING;
                if (row.marker() != 0) {
                    int markerY = rowY + (layout.content() - MARKER_SIZE) / 2;
                    graphics.fill(cursor, markerY, cursor + MARKER_SIZE, markerY + MARKER_SIZE, row.marker());
                    cursor += MARKER_SIZE + MARKER_GAP;
                }
                if (row.hasItem()) {
                    graphics.item(row.item(), cursor, rowY);
                    cursor += ICON_SIZE + ICON_GAP;
                }
                int textY = rowY + (layout.content() - layout.textHeight()) / 2;
                for (int line = 0; line < layout.lines().size(); line++) {
                    graphics.text(this.font, layout.lines().get(line), cursor, textY + line * LINE_HEIGHT, row.color(), true);
                }

                if (row.hasBar()) {
                    int barY = rowY + layout.content();
                    graphics.fill(x + PADDING, barY, x + PADDING + BAR_WIDTH, barY + BAR_HEIGHT, BAR_TRACK_COLOR);
                    graphics.fill(x + PADDING, barY, x + PADDING + Math.round(BAR_WIDTH * row.barFraction()), barY + BAR_HEIGHT,
                            ARGB.opaque(row.barColor()));
                }
                rowY += layout.height();
            }
        }
    }

    private record RowLayout(ApparatusInfoRow row, List<FormattedCharSequence> lines, int textHeight, int content, int height) {
    }

    public static Layout layout(Font font, List<ApparatusInfoRow> rows, int maxWidth) {
        if (rows.isEmpty()) {
            return new Layout(font, List.of(), 0, 0);
        }

        int innerWidth = Math.max(maxWidth - 2 * PADDING, MIN_TEXT_WIDTH);
        List<RowLayout> layouts = new ArrayList<>();
        int width = 0;
        int height = 2 * PADDING;
        for (ApparatusInfoRow row : rows) {
            int prefix = (row.marker() != 0 ? MARKER_SIZE + MARKER_GAP : 0) + (row.hasItem() ? ICON_SIZE + ICON_GAP : 0);
            int textWidth = Math.max(innerWidth - prefix, MIN_TEXT_WIDTH);
            List<FormattedCharSequence> lines = wrap(font, row, textWidth);

            int textHeight = lines.size() * LINE_HEIGHT;
            int content = row.hasItem() ? Math.max(textHeight, ICON_SIZE) : textHeight;
            int rowHeight = content + (row.hasBar() ? BAR_HEIGHT + BAR_GAP : 0);

            int rowWidth = prefix;
            for (FormattedCharSequence line : lines) {
                rowWidth = Math.max(rowWidth, prefix + font.width(line));
            }
            if (row.hasBar()) {
                rowWidth = Math.max(rowWidth, BAR_WIDTH);
            }
            width = Math.max(width, rowWidth);
            height += rowHeight;
            layouts.add(new RowLayout(row, lines, textHeight, content, rowHeight));
        }
        return new Layout(font, layouts, Math.min(width + 2 * PADDING, maxWidth), height);
    }

    private static List<FormattedCharSequence> wrap(Font font, ApparatusInfoRow row, int width) {
        List<FormattedCharSequence> lines = font.split(row.text(), width);
        return lines.isEmpty() ? List.of(FormattedCharSequence.EMPTY) : lines;
    }

    public static int clampX(int anchorX, int panelWidth, int screenWidth) {
        int maxX = screenWidth - EDGE_MARGIN - panelWidth;
        return Math.max(EDGE_MARGIN, Math.min(anchorX, maxX));
    }
}
