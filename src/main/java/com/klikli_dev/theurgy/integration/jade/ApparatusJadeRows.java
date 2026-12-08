// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jade;

import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusInfoRow;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import snownee.jade.api.ITooltip;
import snownee.jade.api.ui.JadeUI;

import java.util.List;

/**
 * Writes {@link ApparatusInfoRow rows} into a Jade tooltip.
 */
public final class ApparatusJadeRows {

    private ApparatusJadeRows() {
    }

    public static void add(ITooltip tooltip, List<ApparatusInfoRow> rows) {
        for (ApparatusInfoRow row : rows) {
            Component text = colored(row);
            if (row.hasItem()) {
                tooltip.add(JadeUI.smallItem(row.item()));
                tooltip.append(text);
            } else {
                tooltip.add(text);
            }
            if (row.hasBar()) {
                tooltip.add(new ApparatusJadeBarElement(row.barFraction(), row.barColor()));
            }
        }
    }

    private static Component colored(ApparatusInfoRow row) {
        if (row.color() == ApparatusInfoRow.TEXT_COLOR) {
            return row.text();
        }
        MutableComponent text = row.text().copy();
        return text.withColor(row.color() & 0xFFFFFF);
    }
}
