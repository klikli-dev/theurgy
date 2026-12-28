// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.render;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

/**
 * Shared GeckoLib model for multiblock apparatus blocks, supporting optional active/lit model and texture variants.
 */
public class ApparatusGeoModel<T extends GeoAnimatable> extends GeoModel<T> {

    public static final DataTicket<Boolean> ACTIVE = DataTicket.create("theurgy_apparatus_active", Boolean.class);

    private final Identifier idleModel;
    private final Identifier activeModel;
    private final Identifier idleTexture;
    private final Identifier activeTexture;
    private final Identifier animation;

    private ApparatusGeoModel(String baseName, String activeName, boolean separateActiveModel, boolean animated) {
        this.idleModel = Theurgy.loc("block/" + baseName);
        this.activeModel = separateActiveModel ? Theurgy.loc("block/" + activeName) : this.idleModel;
        this.idleTexture = Theurgy.loc("textures/block/" + baseName + ".png");
        this.activeTexture = activeName != null ? Theurgy.loc("textures/block/" + activeName + ".png") : this.idleTexture;
        this.animation = animated ? Theurgy.loc("block/" + baseName) : Theurgy.loc("");
    }

    public static <T extends GeoAnimatable> ApparatusGeoModel<T> single(String name) {
        return new ApparatusGeoModel<>(name, null, false, true);
    }

    public static <T extends GeoAnimatable> ApparatusGeoModel<T> staticModel(String name) {
        return new ApparatusGeoModel<>(name, null, false, false);
    }

    public static <T extends GeoAnimatable> ApparatusGeoModel<T> activeTexture(String baseName, String activeName) {
        return new ApparatusGeoModel<>(baseName, activeName, false, true);
    }

    public static <T extends GeoAnimatable> ApparatusGeoModel<T> litVariant(String baseName, String activeName) {
        return new ApparatusGeoModel<>(baseName, activeName, true, true);
    }

    /**
     * Model whose textures are shared with another model, e.g. the two parts of a split apparatus.
     *
     * @param modelName         name of the geo model, without the {@code block/} prefix
     * @param textureName       name of the idle texture, without path or extension
     * @param activeTextureName name of the active texture, without path or extension
     * @param animated          whether the model plays the animation file of the same name
     */
    public static <T extends GeoAnimatable> ApparatusGeoModel<T> sharedTexture(String modelName, String textureName, String activeTextureName, boolean animated) {
        return new ApparatusGeoModel<>(modelName, textureName, activeTextureName, animated);
    }

    private ApparatusGeoModel(String modelName, String textureName, String activeTextureName, boolean animated) {
        this.idleModel = Theurgy.loc("block/" + modelName);
        this.activeModel = this.idleModel;
        this.idleTexture = Theurgy.loc("textures/block/" + textureName + ".png");
        this.activeTexture = Theurgy.loc("textures/block/" + activeTextureName + ".png");
        this.animation = animated ? Theurgy.loc("block/" + modelName) : Theurgy.loc("");
    }

    @Override
    public @NonNull Identifier getModelResource(@NonNull GeoRenderState renderState) {
        boolean active = renderState.getOrDefaultGeckolibData(ACTIVE, false);
        return active ? this.activeModel : this.idleModel;
    }

    @Override
    public @NonNull Identifier getTextureResource(@NonNull GeoRenderState renderState) {
        boolean active = renderState.getOrDefaultGeckolibData(ACTIVE, false);
        return active ? this.activeTexture : this.idleTexture;
    }

    @Override
    public @NonNull Identifier getAnimationResource(T animatable) {
        return this.animation;
    }
}
