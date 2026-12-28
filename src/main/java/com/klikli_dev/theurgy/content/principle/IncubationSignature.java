// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.principle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable signature describing the exact principle combination for signature incubation:
 * one {@link SaltDomain}, one {@link MercuryTier}, and 1 to 3 distinct {@link SulfurAspect}s
 * mapped to 1 to 4 parts each.
 * <p>
 * Equality and hashing are independent of insertion order. Ratios are intentionally NOT reduced,
 * so {@code {fermentative: 2, fixative: 1}} is distinct from {@code {fermentative: 4, fixative: 2}}.
 */
public final class IncubationSignature {
    public static final int MIN_ASPECTS = 1;
    public static final int MAX_ASPECTS = 3;
    public static final int MIN_PARTS = 1;
    public static final int MAX_PARTS = 4;

    private static final Codec<Map<SulfurAspect, Integer>> ASPECTS_CODEC = Codec.unboundedMap(
            SulfurAspect.CODEC,
            Codec.intRange(MIN_PARTS, MAX_PARTS)
    ).validate(IncubationSignature::validateAspectsMap);

    public static final Codec<IncubationSignature> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SaltDomain.CODEC.fieldOf("salt").forGetter(IncubationSignature::salt),
            MercuryTier.CODEC.fieldOf("mercury").forGetter(IncubationSignature::mercury),
            ASPECTS_CODEC.fieldOf("aspects").forGetter(IncubationSignature::aspects)
    ).apply(instance, IncubationSignature::new));

    public static final StreamCodec<ByteBuf, IncubationSignature> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public IncubationSignature decode(ByteBuf buf) {
            var salt = SaltDomain.STREAM_CODEC.decode(buf);
            var mercury = MercuryTier.STREAM_CODEC.decode(buf);
            int count = ByteBufCodecs.VAR_INT.decode(buf);
            if (count < MIN_ASPECTS || count > MAX_ASPECTS) {
                throw new DecoderException("Invalid sulfur aspect count: " + count + " (expected " + MIN_ASPECTS + ".." + MAX_ASPECTS + ")");
            }
            var aspects = new EnumMap<SulfurAspect, Integer>(SulfurAspect.class);
            for (int i = 0; i < count; i++) {
                var aspect = SulfurAspect.STREAM_CODEC.decode(buf);
                int parts = ByteBufCodecs.VAR_INT.decode(buf);
                if (parts < MIN_PARTS || parts > MAX_PARTS) {
                    throw new DecoderException("Invalid parts for aspect " + aspect.getSerializedName() + ": " + parts + " (expected " + MIN_PARTS + ".." + MAX_PARTS + ")");
                }
                if (aspects.put(aspect, parts) != null) {
                    throw new DecoderException("Duplicate sulfur aspect in signature: " + aspect.getSerializedName());
                }
            }
            return new IncubationSignature(salt, mercury, aspects);
        }

        @Override
        public void encode(ByteBuf buf, IncubationSignature signature) {
            SaltDomain.STREAM_CODEC.encode(buf, signature.salt);
            MercuryTier.STREAM_CODEC.encode(buf, signature.mercury);
            ByteBufCodecs.VAR_INT.encode(buf, signature.aspects.size());
            for (var entry : signature.aspects.entrySet()) {
                SulfurAspect.STREAM_CODEC.encode(buf, entry.getKey());
                ByteBufCodecs.VAR_INT.encode(buf, entry.getValue());
            }
        }
    };

    private final SaltDomain salt;
    private final MercuryTier mercury;
    private final Map<SulfurAspect, Integer> aspects;
    private final int totalParts;
    private final int hashCode;

    public IncubationSignature(SaltDomain salt, MercuryTier mercury, Map<SulfurAspect, Integer> aspects) {
        this.salt = Objects.requireNonNull(salt, "salt must not be null");
        this.mercury = Objects.requireNonNull(mercury, "mercury must not be null");
        Objects.requireNonNull(aspects, "aspects must not be null");

        if (aspects.size() < MIN_ASPECTS || aspects.size() > MAX_ASPECTS) {
            throw new IllegalArgumentException(
                    "Signature must contain between " + MIN_ASPECTS + " and " + MAX_ASPECTS + " distinct sulfur aspects, got " + aspects.size()
            );
        }

        var copy = new EnumMap<SulfurAspect, Integer>(SulfurAspect.class);
        int sum = 0;
        for (var entry : aspects.entrySet()) {
            var aspect = Objects.requireNonNull(entry.getKey(), "sulfur aspect key must not be null");
            var parts = Objects.requireNonNull(entry.getValue(), "sulfur aspect parts must not be null");
            if (parts < MIN_PARTS || parts > MAX_PARTS) {
                throw new IllegalArgumentException(
                        "Parts for aspect " + aspect.getSerializedName() + " must be between " + MIN_PARTS + " and " + MAX_PARTS + ", got " + parts
                );
            }
            copy.put(aspect, parts);
            sum += parts;
        }

        this.aspects = Collections.unmodifiableMap(copy);
        this.totalParts = sum;
        this.hashCode = Objects.hash(this.salt, this.mercury, this.aspects);
    }

    public static IncubationSignature of(SaltDomain salt, MercuryTier mercury, SulfurAspect a1, int p1) {
        var map = new EnumMap<SulfurAspect, Integer>(SulfurAspect.class);
        map.put(a1, p1);
        return new IncubationSignature(salt, mercury, map);
    }

    public static IncubationSignature of(SaltDomain salt, MercuryTier mercury, SulfurAspect a1, int p1, SulfurAspect a2, int p2) {
        if (a1 == a2) {
            throw new IllegalArgumentException("Duplicate sulfur aspect: " + a1.getSerializedName());
        }
        var map = new EnumMap<SulfurAspect, Integer>(SulfurAspect.class);
        map.put(a1, p1);
        map.put(a2, p2);
        return new IncubationSignature(salt, mercury, map);
    }

    public static IncubationSignature of(SaltDomain salt, MercuryTier mercury, SulfurAspect a1, int p1, SulfurAspect a2, int p2, SulfurAspect a3, int p3) {
        if (a1 == a2 || a1 == a3 || a2 == a3) {
            throw new IllegalArgumentException("Duplicate sulfur aspect in signature");
        }
        var map = new EnumMap<SulfurAspect, Integer>(SulfurAspect.class);
        map.put(a1, p1);
        map.put(a2, p2);
        map.put(a3, p3);
        return new IncubationSignature(salt, mercury, map);
    }

    private static DataResult<Map<SulfurAspect, Integer>> validateAspectsMap(Map<SulfurAspect, Integer> map) {
        if (map.size() < MIN_ASPECTS || map.size() > MAX_ASPECTS) {
            return DataResult.error(() ->
                    "Signature must contain between " + MIN_ASPECTS + " and " + MAX_ASPECTS + " distinct sulfur aspects, got " + map.size());
        }
        return DataResult.success(map);
    }

    public SaltDomain salt() {
        return this.salt;
    }

    public MercuryTier mercury() {
        return this.mercury;
    }

    /**
     * Unmodifiable map of sulfur aspects to parts, iterated in {@link SulfurAspect} wheel order.
     */
    public Map<SulfurAspect, Integer> aspects() {
        return this.aspects;
    }

    /**
     * Returns the parts dialed for the given aspect, or 0 if not present.
     */
    public int partsOf(SulfurAspect aspect) {
        return this.aspects.getOrDefault(aspect, 0);
    }

    /**
     * Sum of all dialed sulfur parts.
     */
    public int totalParts() {
        return this.totalParts;
    }

    /**
     * Canonical compact string representation (stable order for logging/debugging).
     */
    public String format() {
        var sb = new StringBuilder();
        sb.append(this.salt.getSerializedName()).append('/').append(this.mercury.getSerializedName()).append('[');
        boolean first = true;
        for (var entry : this.aspects.entrySet()) {
            if (!first) {
                sb.append(", ");
            }
            sb.append(entry.getKey().getSerializedName()).append(':').append(entry.getValue());
            first = false;
        }
        sb.append(']');
        return sb.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof IncubationSignature that)) return false;
        return this.salt == that.salt && this.mercury == that.mercury && this.aspects.equals(that.aspects);
    }

    @Override
    public int hashCode() {
        return this.hashCode;
    }

    @Override
    public String toString() {
        return "IncubationSignature{" + this.format() + "}";
    }
}
